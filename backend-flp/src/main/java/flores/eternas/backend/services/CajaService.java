package flores.eternas.backend.services;

import flores.eternas.backend.dto.CajaDTO;
import flores.eternas.backend.model.MovimientoStock;
import flores.eternas.backend.model.PagoPedido;
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.model.Persona;
import flores.eternas.backend.model.enums.TipoMovimientoStock;
import flores.eternas.backend.repository.MovimientoStockRepository;
import flores.eternas.backend.repository.PagoPedidoRepository;
import flores.eternas.backend.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CajaService {

    private static final String[] MESES = {
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    private final PagoPedidoRepository pagoPedidoRepository;
    private final MovimientoStockRepository movimientoStockRepository;
    private final PedidoRepository pedidoRepository;

    public CajaService(PagoPedidoRepository pagoPedidoRepository,
                       MovimientoStockRepository movimientoStockRepository,
                       PedidoRepository pedidoRepository) {
        this.pagoPedidoRepository = pagoPedidoRepository;
        this.movimientoStockRepository = movimientoStockRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public CajaDTO obtenerCaja(Integer anioParam, Integer mesParam, LocalDate diaParam) {
        LocalDate hoy = LocalDate.now();
        int anio = anioParam != null ? anioParam : hoy.getYear();
        Integer mes = (mesParam != null && mesParam >= 1 && mesParam <= 12) ? mesParam : null;

        LocalDate inicioPeriodo;
        LocalDate finPeriodo;
        if (mes != null) {
            YearMonth ym = YearMonth.of(anio, mes);
            inicioPeriodo = ym.atDay(1);
            finPeriodo = ym.atEndOfMonth();
        } else {
            finPeriodo = hoy;
            inicioPeriodo = hoy.minusDays(29);
        }

        LocalDateTime desde = inicioPeriodo.atStartOfDay();
        LocalDateTime hasta = finPeriodo.atTime(LocalTime.MAX);

        Map<LocalDate, BigDecimal> ingresosPorDia = new LinkedHashMap<>();
        Map<LocalDate, BigDecimal> egresosPorDia = new LinkedHashMap<>();
        for (LocalDate d = inicioPeriodo; !d.isAfter(finPeriodo); d = d.plusDays(1)) {
            ingresosPorDia.put(d, BigDecimal.ZERO);
            egresosPorDia.put(d, BigDecimal.ZERO);
        }

        List<PagoPedido> pagosPeriodo = pagoPedidoRepository.findByFechaBetween(desde, hasta);
        List<CajaDTO.IngresoDetalleDTO> detalleIngresos = new ArrayList<>();
        for (PagoPedido pago : pagosPeriodo) {
            if (pago.getFecha() == null || pago.getMonto() == null) continue;
            LocalDate fecha = pago.getFecha().toLocalDate();
            if (ingresosPorDia.containsKey(fecha)) {
                ingresosPorDia.put(fecha, ingresosPorDia.get(fecha).add(pago.getMonto()));
            }
            Pedido pedido = pago.getPedido();
            String cliente = nombreCliente(pedido);
            detalleIngresos.add(new CajaDTO.IngresoDetalleDTO(
                    pago.getFecha(),
                    pedido != null ? pedido.getId() : null,
                    cliente,
                    pago.getReferencia(),
                    pago.getMonto()
            ));
        }
        detalleIngresos.sort((a, b) -> b.getFecha().compareTo(a.getFecha()));

        List<MovimientoStock> consumosPeriodo = movimientoStockRepository
                .findByTipoAndFechaBetween(TipoMovimientoStock.CONSUMO, desde, hasta);
        List<CajaDTO.EgresoDetalleDTO> detalleEgresos = new ArrayList<>();
        for (MovimientoStock mov : consumosPeriodo) {
            if (mov.getFecha() == null) continue;
            BigDecimal costoUnitario = mov.getCostoUnitario() != null ? mov.getCostoUnitario() : BigDecimal.ZERO;
            BigDecimal cantidad = mov.getCantidad() != null ? mov.getCantidad() : BigDecimal.ZERO;
            BigDecimal total = costoUnitario.multiply(cantidad);
            LocalDate fecha = mov.getFecha().toLocalDate();
            if (egresosPorDia.containsKey(fecha)) {
                egresosPorDia.put(fecha, egresosPorDia.get(fecha).add(total));
            }
            detalleEgresos.add(new CajaDTO.EgresoDetalleDTO(
                    mov.getFecha(),
                    mov.getPedidoId(),
                    mov.getInventario() != null ? mov.getInventario().getNombreInventario() : "Insumo",
                    cantidad,
                    costoUnitario,
                    total,
                    mov.getMotivo()
            ));
        }
        detalleEgresos.sort((a, b) -> b.getFecha().compareTo(a.getFecha()));

        List<CajaDTO.DiaCajaDTO> dias = new ArrayList<>();
        BigDecimal totalIngresos = BigDecimal.ZERO;
        BigDecimal totalEgresos = BigDecimal.ZERO;
        for (Map.Entry<LocalDate, BigDecimal> entry : ingresosPorDia.entrySet()) {
            LocalDate fecha = entry.getKey();
            BigDecimal ing = entry.getValue();
            BigDecimal egr = egresosPorDia.getOrDefault(fecha, BigDecimal.ZERO);
            dias.add(new CajaDTO.DiaCajaDTO(fecha, ing, egr, ing.subtract(egr)));
            totalIngresos = totalIngresos.add(ing);
            totalEgresos = totalEgresos.add(egr);
        }

        LocalDate diaConsulta = diaParam != null ? diaParam : hoy;
        LocalDateTime diaDesde = diaConsulta.atStartOfDay();
        LocalDateTime diaHasta = diaConsulta.atTime(LocalTime.MAX);

        List<PagoPedido> pagosDia = pagoPedidoRepository.findByFechaBetween(diaDesde, diaHasta);
        BigDecimal ingresosDia = pagosDia.stream()
                .map(p -> p.getMonto() != null ? p.getMonto() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<MovimientoStock> egresosDiaMovs = movimientoStockRepository
                .findByTipoAndFechaBetween(TipoMovimientoStock.CONSUMO, diaDesde, diaHasta);
        BigDecimal egresosDia = egresosDiaMovs.stream()
                .map(m -> (m.getCostoUnitario() != null ? m.getCostoUnitario() : BigDecimal.ZERO)
                        .multiply(m.getCantidad() != null ? m.getCantidad() : BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        CajaDTO.ResultadoDiaDTO resultadoDia = new CajaDTO.ResultadoDiaDTO(
                diaConsulta,
                ingresosDia,
                egresosDia,
                ingresosDia.subtract(egresosDia),
                pagosDia.size()
        );

        List<CajaDTO.PedidoMiniDTO> pedidosRecientes = pedidoRepository.findAllByOrderByFechaCreacionDesc()
                .stream()
                .limit(8)
                .map(p -> new CajaDTO.PedidoMiniDTO(
                        p.getId(),
                        nombreCliente(p),
                        p.getTotalPedido(),
                        p.getMontoPagado(),
                        p.getEstado() != null ? p.getEstado().name() : null,
                        p.getFechaCreacion()
                ))
                .collect(Collectors.toList());

        LocalDateTime anioDesde = LocalDateTime.of(anio, 1, 1, 0, 0);
        LocalDateTime anioHasta = LocalDateTime.of(anio, 12, 31, 23, 59, 59);
        BigDecimal[] ingMes = new BigDecimal[12];
        BigDecimal[] egrMes = new BigDecimal[12];
        for (int i = 0; i < 12; i++) {
            ingMes[i] = BigDecimal.ZERO;
            egrMes[i] = BigDecimal.ZERO;
        }
        for (PagoPedido pago : pagoPedidoRepository.findByFechaBetween(anioDesde, anioHasta)) {
            if (pago.getFecha() == null || pago.getMonto() == null) continue;
            int idx = pago.getFecha().getMonthValue() - 1;
            ingMes[idx] = ingMes[idx].add(pago.getMonto());
        }
        for (MovimientoStock mov : movimientoStockRepository
                .findByTipoAndFechaBetween(TipoMovimientoStock.CONSUMO, anioDesde, anioHasta)) {
            if (mov.getFecha() == null) continue;
            int idx = mov.getFecha().getMonthValue() - 1;
            BigDecimal total = (mov.getCostoUnitario() != null ? mov.getCostoUnitario() : BigDecimal.ZERO)
                    .multiply(mov.getCantidad() != null ? mov.getCantidad() : BigDecimal.ZERO);
            egrMes[idx] = egrMes[idx].add(total);
        }
        List<CajaDTO.MesResumenDTO> meses = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            meses.add(new CajaDTO.MesResumenDTO(i + 1, MESES[i], ingMes[i], egrMes[i]));
        }

        return new CajaDTO(anio, mes, dias, totalIngresos, totalEgresos,
                totalIngresos.subtract(totalEgresos), detalleIngresos, detalleEgresos,
                resultadoDia, pedidosRecientes, meses);
    }

    private String nombreCliente(Pedido pedido) {
        if (pedido == null) return "—";
        if (pedido.getCliente() != null) {
            Persona persona = pedido.getCliente();
            if (persona.getNombreCliente() != null && !persona.getNombreCliente().isBlank()) {
                return persona.getNombreCliente();
            }
        }
        return pedido.getEmailCliente() != null ? pedido.getEmailCliente() : "—";
    }
}
