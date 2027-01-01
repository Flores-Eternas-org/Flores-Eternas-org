package flores.eternas.backend.services;

import flores.eternas.backend.exception.StockInsuficienteException;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.ReservaInsumo;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.EstadoReserva;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.PedidoRepository;
import flores.eternas.backend.repository.ReservaInsumoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gestiona reservas transaccionales de insumos: creación, consumo, liberación y vencimiento.
 * @author santiago
 */
@Service
public class ReservaInsumoService {

    private final ReservaInsumoRepository reservaInsumoRepository;
    private final InventarioRepository inventarioRepository;
    private final PedidoRepository pedidoRepository;
    private final MovimientoStockService movimientoStockService;
    private final long ttlMinutos;

    public ReservaInsumoService(ReservaInsumoRepository reservaInsumoRepository,
                                InventarioRepository inventarioRepository,
                                PedidoRepository pedidoRepository,
                                MovimientoStockService movimientoStockService,
                                @Value("${stock.reserva.ttl-minutos:45}") long ttlMinutos) {
        this.reservaInsumoRepository = reservaInsumoRepository;
        this.inventarioRepository = inventarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.movimientoStockService = movimientoStockService;
        this.ttlMinutos = ttlMinutos;
    }

    /**
     * Reserva de forma atómica las cantidades de insumos requeridas por un pedido.
     * Los insumos con stock ilimitado (null) no generan reserva.
     * @author santiago
     */
    @Transactional
    public void reservarParaPedido(Long pedidoId, Map<Long, BigDecimal> cantidadesPorInsumo) {
        if (cantidadesPorInsumo == null || cantidadesPorInsumo.isEmpty()) {
            return;
        }

        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + pedidoId));

        if (pedido.getEstado() == Estado.CANCELADO) {
            throw new ValidacionException("No se puede iniciar el pago de un pedido cancelado.");
        }
        if (estaPagadoCompletamente(pedido)) {
            throw new ValidacionException("El pedido ya fue pagado completamente.");
        }

        Instant ahora = Instant.now();
        List<Long> insumosIds = new ArrayList<>(cantidadesPorInsumo.keySet());
        Collections.sort(insumosIds);

        List<StockInsuficienteException.DetalleStockInsuficiente> faltantes = new ArrayList<>();

        for (Long insumoId : insumosIds) {
            BigDecimal cantidad = cantidadesPorInsumo.get(insumoId);
            if (cantidad == null || cantidad.signum() <= 0) {
                throw new ValidacionException("La cantidad debe ser mayor a cero para el insumo: " + insumoId);
            }

            Inventario insumo = inventarioRepository.findByIdForUpdate(insumoId)
                    .orElseThrow(() -> new EntityNotFoundException("Insumo no encontrado: " + insumoId));

            ReservaInsumo existente = reservaInsumoRepository
                    .findByPedidoIdAndInventarioId(pedidoId, insumoId).orElse(null);
            if (existente != null && existente.getEstado() == EstadoReserva.CONSUMIDA) {
                continue;
            }

            boolean disponible = insumo.getEstado() == Estado.DISPONIBLE;
            if (insumo.getStock() == null) {
                if (!disponible) {
                    faltantes.add(StockInsuficienteException.DetalleStockInsuficiente.deInsumo(
                            insumoId,
                            insumo.getNombreInventario(),
                            cantidad,
                            BigDecimal.ZERO,
                            insumo.getUnidadMedida()
                    ));
                }
                continue;
            }

            BigDecimal reservadoTotal = reservadoActivo(insumoId, ahora);
            BigDecimal reservadoDeEstePedido = esReservaActivaVigente(existente, ahora)
                    ? existente.getCantidad() : BigDecimal.ZERO;
            BigDecimal reservadoOtros = reservadoTotal.subtract(reservadoDeEstePedido).max(BigDecimal.ZERO);
            BigDecimal vendible = insumo.getStock().subtract(reservadoOtros).max(BigDecimal.ZERO);

            if (!disponible || vendible.compareTo(cantidad) < 0) {
                faltantes.add(StockInsuficienteException.DetalleStockInsuficiente.deInsumo(
                        insumoId,
                        insumo.getNombreInventario(),
                        cantidad,
                        disponible ? vendible : BigDecimal.ZERO,
                        insumo.getUnidadMedida()
                ));
                continue;
            }

            ReservaInsumo reserva = existente != null ? existente : new ReservaInsumo();
            if (reserva.getId() == null) {
                reserva.setPedido(pedido);
                reserva.setInventario(insumo);
                reserva.setFechaCreacion(ahora);
            }
            reserva.setCantidad(cantidad);
            reserva.setCostoUnitario(insumo.getPrecioCosto());
            reserva.setEstado(EstadoReserva.ACTIVA);
            reserva.setFechaExpiracion(ahora.plusSeconds(ttlMinutos * 60));
            reserva.setFechaResolucion(null);
            reserva.setMotivo(null);
            reservaInsumoRepository.save(reserva);
        }

        if (!faltantes.isEmpty()) {
            throw new StockInsuficienteException(faltantes);
        }
    }

    /**
     * Consume las reservas de insumos de un pedido al aprobarse el pago completo.
     * Si un insumo ya no alcanza, marca el pedido para revisión sin dejar stock negativo.
     * @author santiago
     */
    @Transactional
    public void consumirReservasPedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + pedidoId));

        List<ReservaInsumo> reservas = reservaInsumoRepository.findByPedidoIdForUpdate(pedidoId);
        Instant ahora = Instant.now();

        for (ReservaInsumo reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.CONSUMIDA) {
                continue;
            }

            Inventario insumo = inventarioRepository.findByIdForUpdate(reserva.getInventario().getId())
                    .orElseThrow(() -> new EntityNotFoundException("Insumo no encontrado: " + reserva.getInventario().getId()));

            if (insumo.getStock() == null) {
                reserva.setEstado(EstadoReserva.CONSUMIDA);
                reserva.setFechaResolucion(ahora);
                reserva.setMotivo("Pago aprobado (stock ilimitado)");
                reservaInsumoRepository.save(reserva);
                registrarConsumo(reserva, insumo, pedido, ahora);
                continue;
            }

            if (esReservaActivaVigente(reserva, ahora)) {
                if (insumo.getStock().compareTo(reserva.getCantidad()) < 0) {
                    marcarRevision(pedido, insumo, reserva, "Pago aprobado sin stock disponible");
                    continue;
                }
                descontarStock(insumo, reserva.getCantidad());
                reserva.setEstado(EstadoReserva.CONSUMIDA);
                reserva.setFechaResolucion(ahora);
                reserva.setMotivo("Pago aprobado");
                reservaInsumoRepository.save(reserva);
                registrarConsumo(reserva, insumo, pedido, ahora);
                continue;
            }

            BigDecimal reservadoActivo = reservadoActivo(insumo.getId(), ahora);
            boolean hayStock = insumo.getStock().subtract(reservadoActivo).compareTo(reserva.getCantidad()) >= 0;

            if (!hayStock) {
                marcarRevision(pedido, insumo, reserva, "Pago aprobado sin stock disponible");
                continue;
            }

            descontarStock(insumo, reserva.getCantidad());
            reserva.setEstado(EstadoReserva.CONSUMIDA);
            reserva.setFechaResolucion(ahora);
            reserva.setMotivo("Pago aprobado con reserva vencida o liberada");
            reservaInsumoRepository.save(reserva);
            registrarConsumo(reserva, insumo, pedido, ahora);
        }
    }

    private void registrarConsumo(ReservaInsumo reserva, Inventario insumo, Pedido pedido, Instant ahora) {
        BigDecimal costo = reserva.getCostoUnitario() != null
                ? reserva.getCostoUnitario()
                : insumo.getPrecioCosto();
        movimientoStockService.registrarConsumo(
                insumo,
                reserva.getCantidad(),
                costo,
                pedido != null ? pedido.getId() : null,
                java.time.LocalDateTime.ofInstant(ahora, java.time.ZoneId.systemDefault())
        );
    }

    /**
     * Libera las reservas activas de insumos de un pedido sin modificar el stock físico.
     * @author santiago
     */
    @Transactional
    public void liberarReservasPedido(Long pedidoId, String motivo) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId).orElse(null);
        if (pedido == null) {
            return;
        }

        List<ReservaInsumo> reservas = reservaInsumoRepository.findByPedidoIdForUpdate(pedidoId);
        Instant ahora = Instant.now();
        for (ReservaInsumo reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.ACTIVA) {
                reserva.setEstado(EstadoReserva.LIBERADA);
                reserva.setFechaResolucion(ahora);
                reserva.setMotivo(motivo);
                reservaInsumoRepository.save(reserva);
            }
        }
    }

    /**
     * Renueva el vencimiento de las reservas activas de insumos tras un abono parcial.
     * @author santiago
     */
    @Transactional
    public void renovarReservasActivasPedido(Long pedidoId) {
        List<ReservaInsumo> reservas = reservaInsumoRepository.findByPedidoIdForUpdate(pedidoId);
        Instant ahora = Instant.now();
        for (ReservaInsumo reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.ACTIVA) {
                reserva.setFechaExpiracion(ahora.plusSeconds(ttlMinutos * 60));
                reservaInsumoRepository.save(reserva);
            }
        }
    }

    @Transactional
    public int expirarReservasVencidas() {
        return reservaInsumoRepository.expirarVencidas(
                EstadoReserva.EXPIRADA,
                EstadoReserva.ACTIVA,
                Instant.now(),
                "Vencimiento de reserva"
        );
    }

    @Transactional(readOnly = true)
    public BigDecimal reservadoActivo(Long inventarioId, Instant ahora) {
        BigDecimal total = reservaInsumoRepository.sumarCantidadActivaPorInsumo(inventarioId, EstadoReserva.ACTIVA, ahora);
        return total != null ? total : BigDecimal.ZERO;
    }

    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> reservadoActivoPorInsumos(Collection<Long> inventarioIds, Instant ahora) {
        Map<Long, BigDecimal> resultado = new HashMap<>();
        if (inventarioIds == null || inventarioIds.isEmpty()) {
            return resultado;
        }
        for (Object[] fila : reservaInsumoRepository.sumarCantidadesActivasPorInsumos(inventarioIds, EstadoReserva.ACTIVA, ahora)) {
            Long inventarioId = ((Number) fila[0]).longValue();
            BigDecimal total = fila[1] instanceof BigDecimal bd ? bd : new BigDecimal(fila[1].toString());
            resultado.put(inventarioId, total);
        }
        return resultado;
    }

    private boolean esReservaActivaVigente(ReservaInsumo reserva, Instant ahora) {
        return reserva != null
                && reserva.getEstado() == EstadoReserva.ACTIVA
                && reserva.getFechaExpiracion() != null
                && reserva.getFechaExpiracion().isAfter(ahora);
    }

    private boolean estaPagadoCompletamente(Pedido pedido) {
        if (pedido.getTotalPedido() == null) {
            return false;
        }
        return pedido.getMontoPagado() != null
                && pedido.getMontoPagado().compareTo(pedido.getTotalPedido()) >= 0
                && pedido.getTotalPedido().signum() > 0;
    }

    private void descontarStock(Inventario insumo, BigDecimal cantidad) {
        if (insumo.getStock() != null) {
            insumo.setStock(insumo.getStock().subtract(cantidad).max(BigDecimal.ZERO));
            inventarioRepository.save(insumo);
        }
    }

    private void marcarRevision(Pedido pedido, Inventario insumo, ReservaInsumo reserva, String motivo) {
        String cantidad = reserva.getCantidad() != null
                ? reserva.getCantidad().stripTrailingZeros().toPlainString() : "0";
        String unidad = insumo.getUnidadMedida() != null ? insumo.getUnidadMedida().name() : "";
        String nota = "Pago aprobado sin stock disponible: " + insumo.getNombreInventario()
                + " (" + cantidad + " " + unidad + ")";
        if (pedido.getNotaRevision() == null || pedido.getNotaRevision().isBlank()) {
            pedido.setNotaRevision(nota);
        } else if (!pedido.getNotaRevision().contains(insumo.getNombreInventario())) {
            pedido.setNotaRevision(pedido.getNotaRevision() + "; " + nota);
        }
        pedido.setRequiereRevision(true);
        pedidoRepository.save(pedido);

        if (reserva.getEstado() == EstadoReserva.ACTIVA) {
            reserva.setEstado(EstadoReserva.EXPIRADA);
            reserva.setFechaResolucion(Instant.now());
            reserva.setMotivo(motivo);
            reservaInsumoRepository.save(reserva);
        }
    }
}
