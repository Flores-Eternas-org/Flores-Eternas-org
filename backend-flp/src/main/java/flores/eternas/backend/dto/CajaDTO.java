package flores.eternas.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CajaDTO {

    private Integer anio;
    private Integer mes;
    private List<DiaCajaDTO> dias;
    private BigDecimal totalIngresos;
    private BigDecimal totalEgresos;
    private BigDecimal ganancia;
    private List<IngresoDetalleDTO> detalleIngresos;
    private List<EgresoDetalleDTO> detalleEgresos;
    private ResultadoDiaDTO resultadoDia;
    private List<PedidoMiniDTO> pedidosRecientes;
    private List<MesResumenDTO> meses;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DiaCajaDTO {
        private LocalDate fecha;
        private BigDecimal ingresos;
        private BigDecimal egresos;
        private BigDecimal ganancia;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IngresoDetalleDTO {
        private LocalDateTime fecha;
        private Long pedidoId;
        private String cliente;
        private String referencia;
        private BigDecimal monto;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EgresoDetalleDTO {
        private LocalDateTime fecha;
        private Long pedidoId;
        private String insumo;
        private BigDecimal cantidad;
        private BigDecimal costoUnitario;
        private BigDecimal total;
        private String motivo;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResultadoDiaDTO {
        private LocalDate fecha;
        private BigDecimal ingresos;
        private BigDecimal egresos;
        private BigDecimal ganancia;
        private long pedidosPagados;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PedidoMiniDTO {
        private Long id;
        private String cliente;
        private BigDecimal total;
        private BigDecimal montoPagado;
        private String estado;
        private LocalDateTime fechaCreacion;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MesResumenDTO {
        private int mes;
        private String nombreMes;
        private BigDecimal ingresos;
        private BigDecimal egresos;
    }
}
