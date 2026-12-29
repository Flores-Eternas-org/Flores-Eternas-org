package flores.eternas.backend.dto;

import java.math.BigDecimal;

import flores.eternas.backend.model.enums.UnidadMedida;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Adicion opcional disponible para un ramo de catalogo.
 * @author santiago
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RamoAdicionDTO {

    private Long inventarioId;
    private String nombre;
    private String descripcion;
    private BigDecimal precioVenta;
    private UnidadMedida unidadMedida;
    private BigDecimal stockVendible;
    private boolean disponibleEfectivo;
}
