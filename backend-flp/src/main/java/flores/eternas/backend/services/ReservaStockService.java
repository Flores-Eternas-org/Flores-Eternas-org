package flores.eternas.backend.services;

import flores.eternas.backend.exception.StockInsuficienteException;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.ReservaStock;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.EstadoReserva;
import flores.eternas.backend.repository.PedidoRepository;
import flores.eternas.backend.repository.RamoRepository;
import flores.eternas.backend.repository.ReservaStockRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gestiona reservas transaccionales de stock de ramos: creación, consumo, liberación y vencimiento.
 * @author santiago
 */
@Service
public class ReservaStockService {

    private final ReservaStockRepository reservaStockRepository;
    private final RamoRepository ramoRepository;
    private final PedidoRepository pedidoRepository;
    private final long ttlMinutos;

    public ReservaStockService(ReservaStockRepository reservaStockRepository,
                               RamoRepository ramoRepository,
                               PedidoRepository pedidoRepository,
                               @Value("${stock.reserva.ttl-minutos:45}") long ttlMinutos) {
        this.reservaStockRepository = reservaStockRepository;
        this.ramoRepository = ramoRepository;
        this.pedidoRepository = pedidoRepository;
        this.ttlMinutos = ttlMinutos;
    }

    /**
     * Reserva de forma atómica las cantidades solicitadas para un pedido.
     * Bloquea pedido y ramos en orden ascendente de ID para evitar interbloqueos.
     * @param pedidoId identificación del pedido
     * @param cantidadesPorRamo cantidades agrupadas por ramo
     * @author santiago
     */
    @Transactional
    public void reservarParaPedido(Long pedidoId, Map<Long, Integer> cantidadesPorRamo) {
        if (cantidadesPorRamo == null || cantidadesPorRamo.isEmpty()) {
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
        List<Long> ramosIds = new ArrayList<>(cantidadesPorRamo.keySet());
        Collections.sort(ramosIds);

        List<StockInsuficienteException.DetalleStockInsuficiente> faltantes = new ArrayList<>();

        for (Long ramoId : ramosIds) {
            Integer cantidad = cantidadesPorRamo.get(ramoId);
            if (cantidad == null || cantidad <= 0) {
                throw new ValidacionException("La cantidad debe ser mayor a cero para el ramo: " + ramoId);
            }

            Ramo ramo = ramoRepository.findByIdForUpdate(ramoId)
                    .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado: " + ramoId));

            ReservaStock existente = reservaStockRepository.findByPedidoIdAndRamoId(pedidoId, ramoId).orElse(null);
            if (existente != null && existente.getEstado() == EstadoReserva.CONSUMIDA) {
                continue;
            }

            long reservadoTotal = reservadoActivo(ramoId, ahora);
            long reservadoDeEstePedido = esReservaActivaVigente(existente, ahora) ? existente.getCantidad() : 0L;
            long reservadoOtros = Math.max(0L, reservadoTotal - reservadoDeEstePedido);
            long vendible = ramo.getStock() == null
                    ? Long.MAX_VALUE
                    : Math.max(0L, (long) ramo.getStock() - reservadoOtros);

            if (!Boolean.TRUE.equals(ramo.getDisponible()) || vendible < cantidad) {
                int disponible = vendible == Long.MAX_VALUE ? cantidad : (int) Math.min(Integer.MAX_VALUE, vendible);
                faltantes.add(new StockInsuficienteException.DetalleStockInsuficiente(
                        ramoId,
                        ramo.getNombreRamo(),
                        cantidad,
                        Boolean.TRUE.equals(ramo.getDisponible()) ? disponible : 0
                ));
                continue;
            }

            ReservaStock reserva = existente != null ? existente : new ReservaStock();
            if (reserva.getId() == null) {
                reserva.setPedido(pedido);
                reserva.setRamo(ramo);
                reserva.setFechaCreacion(ahora);
            }
            reserva.setCantidad(cantidad);
            reserva.setEstado(EstadoReserva.ACTIVA);
            reserva.setFechaExpiracion(ahora.plusSeconds(ttlMinutos * 60));
            reserva.setFechaResolucion(null);
            reserva.setMotivo(null);
            reservaStockRepository.save(reserva);
        }

        if (!faltantes.isEmpty()) {
            throw new StockInsuficienteException(faltantes);
        }
    }

    /**
     * Consume las reservas de un pedido al aprobarse el pago completo.
     * Si una reserva venció o fue liberada, intenta consumir stock disponible actual;
     * si no hay, marca el pedido para revisión sin dejar stock negativo.
     * @param pedidoId identificación del pedido
     * @author santiago
     */
    @Transactional
    public void consumirReservasPedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + pedidoId));

        List<ReservaStock> reservas = reservaStockRepository.findByPedidoIdForUpdate(pedidoId);
        Instant ahora = Instant.now();

        for (ReservaStock reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.CONSUMIDA) {
                continue;
            }

            Ramo ramo = ramoRepository.findByIdForUpdate(reserva.getRamo().getId())
                    .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado: " + reserva.getRamo().getId()));

            if (esReservaActivaVigente(reserva, ahora)) {
                if (ramo.getStock() != null && ramo.getStock() < reserva.getCantidad()) {
                    marcarRevision(pedido, ramo, reserva, "Pago aprobado sin stock disponible");
                    continue;
                }
                descontarStockSiAplica(ramo, reserva.getCantidad());
                reserva.setEstado(EstadoReserva.CONSUMIDA);
                reserva.setFechaResolucion(ahora);
                reserva.setMotivo("Pago aprobado");
                reservaStockRepository.save(reserva);
                continue;
            }

            long reservadoActivo = reservadoActivo(ramo.getId(), ahora);
            boolean hayStock = ramo.getStock() == null
                    || (long) ramo.getStock() - reservadoActivo >= reserva.getCantidad();

            if (!hayStock) {
                marcarRevision(pedido, ramo, reserva, "Pago aprobado sin stock disponible");
                continue;
            }

            descontarStockSiAplica(ramo, reserva.getCantidad());
            reserva.setEstado(EstadoReserva.CONSUMIDA);
            reserva.setFechaResolucion(ahora);
            reserva.setMotivo("Pago aprobado con reserva vencida o liberada");
            reservaStockRepository.save(reserva);
        }
    }

    /**
     * Libera las reservas activas de un pedido sin modificar el stock físico.
     * @param pedidoId identificación del pedido
     * @param motivo motivo de liberación
     * @author santiago
     */
    @Transactional
    public void liberarReservasPedido(Long pedidoId, String motivo) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId).orElse(null);
        if (pedido == null) {
            return;
        }

        List<ReservaStock> reservas = reservaStockRepository.findByPedidoIdForUpdate(pedidoId);
        Instant ahora = Instant.now();
        for (ReservaStock reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.ACTIVA) {
                reserva.setEstado(EstadoReserva.LIBERADA);
                reserva.setFechaResolucion(ahora);
                reserva.setMotivo(motivo);
                reservaStockRepository.save(reserva);
            }
        }
    }

    /**
     * Renueva el vencimiento de las reservas activas de un pedido tras un abono parcial aprobado.
     * @param pedidoId identificación del pedido
     * @author santiago
     */
    @Transactional
    public void renovarReservasActivasPedido(Long pedidoId) {
        List<ReservaStock> reservas = reservaStockRepository.findByPedidoIdForUpdate(pedidoId);
        Instant ahora = Instant.now();
        for (ReservaStock reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.ACTIVA) {
                reserva.setFechaExpiracion(ahora.plusSeconds(ttlMinutos * 60));
                reservaStockRepository.save(reserva);
            }
        }
    }

    /**
     * Marca como expiradas las reservas activas cuyo vencimiento ya pasó.
     * @return cantidad de reservas actualizadas
     * @author santiago
     */
    @Transactional
    public int expirarReservasVencidas() {
        return reservaStockRepository.expirarVencidas(
                EstadoReserva.EXPIRADA,
                EstadoReserva.ACTIVA,
                Instant.now(),
                "Vencimiento de reserva"
        );
    }

    @Transactional(readOnly = true)
    public long reservadoActivo(Long ramoId, Instant ahora) {
        Long total = reservaStockRepository.sumarCantidadActivaPorRamo(ramoId, EstadoReserva.ACTIVA, ahora);
        return total != null ? total : 0L;
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> reservadoActivoPorRamos(Collection<Long> ramoIds, Instant ahora) {
        Map<Long, Long> resultado = new HashMap<>();
        if (ramoIds == null || ramoIds.isEmpty()) {
            return resultado;
        }
        for (Object[] fila : reservaStockRepository.sumarCantidadesActivasPorRamos(ramoIds, EstadoReserva.ACTIVA, ahora)) {
            Long ramoId = ((Number) fila[0]).longValue();
            Long total = ((Number) fila[1]).longValue();
            resultado.put(ramoId, total);
        }
        return resultado;
    }

    /**
     * Calcula la disponibilidad efectiva según el stock total y las reservas activas.
     * @author santiago
     */
    public boolean esDisponibleEfectivo(Ramo ramo, long reservadoActivo) {
        if (!Boolean.TRUE.equals(ramo.getDisponible())) {
            return false;
        }
        return ramo.getStock() == null || (long) ramo.getStock() - reservadoActivo > 0;
    }

    /**
     * Calcula el stock vendible (null significa ilimitado).
     * @author santiago
     */
    public Integer stockVendible(Ramo ramo, long reservadoActivo) {
        if (ramo.getStock() == null) {
            return null;
        }
        long vendible = (long) ramo.getStock() - reservadoActivo;
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, vendible));
    }

    private boolean esReservaActivaVigente(ReservaStock reserva, Instant ahora) {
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

    private void descontarStockSiAplica(Ramo ramo, Integer cantidad) {
        if (ramo.getStock() != null) {
            ramo.setStock(Math.max(0, ramo.getStock() - cantidad));
            ramoRepository.save(ramo);
        }
    }

    private void marcarRevision(Pedido pedido, Ramo ramo, ReservaStock reserva, String motivo) {
        String nota = "Pago aprobado sin stock disponible: " + ramo.getNombreRamo();
        if (pedido.getNotaRevision() == null || pedido.getNotaRevision().isBlank()) {
            pedido.setNotaRevision(nota);
        } else if (!pedido.getNotaRevision().contains(ramo.getNombreRamo())) {
            pedido.setNotaRevision(pedido.getNotaRevision() + "; " + nota);
        }
        pedido.setRequiereRevision(true);
        pedidoRepository.save(pedido);

        if (reserva.getEstado() == EstadoReserva.ACTIVA) {
            reserva.setEstado(EstadoReserva.EXPIRADA);
            reserva.setFechaResolucion(Instant.now());
            reserva.setMotivo(motivo);
            reservaStockRepository.save(reserva);
        }
    }
}
