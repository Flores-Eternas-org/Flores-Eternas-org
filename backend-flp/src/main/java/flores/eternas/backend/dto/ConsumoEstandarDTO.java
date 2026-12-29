package flores.eternas.backend.dto;

import java.math.BigDecimal;
import java.util.List;

import flores.eternas.backend.model.enums.UnidadMedida;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Regla de consumo de insumo expuesta a administración.
 * @author santiago
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConsumoEstandarDTO {

    private Long id;
    private Long inventarioInsumoId;
    private String nombreInsumo;
    private UnidadMedida unidadMedida;
    private Long tipoFlorId;
    private Long ramoId;
    private Long inventarioAdicionId;
    private Boolean basePersonalizado;
    private BigDecimal cantidad;
    private String descripcion;
    private Boolean activo;

    /**
     * Petición para reemplazar las reglas activas de un ámbito.
     * @author santiago
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReemplazoRequest {
        private String ambito;
        private Long referenciaId;
        private List<ReglaRequest> reglas;
    }

    /**
     * Regla individual enviada desde administración.
     * @author santiago
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReglaRequest {
        private Long inventarioInsumoId;
        private BigDecimal cantidad;
        private String descripcion;
    }
}
