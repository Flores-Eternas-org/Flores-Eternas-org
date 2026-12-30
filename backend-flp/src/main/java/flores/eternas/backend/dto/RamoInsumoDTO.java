package flores.eternas.backend.dto;

import java.math.BigDecimal;

import flores.eternas.backend.model.enums.UnidadMedida;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Insumo configurado como consumo de un ramo de catalogo.
 * La cantidad se descuenta del inventario al publicar/actualizar el ramo.
 *
 * @author santiago
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RamoInsumoDTO {

    private Long id;
    private Long inventarioInsumoId;
    private String nombreInsumo;
    private UnidadMedida unidadMedida;
    private BigDecimal cantidad;
    private String descripcion;
}
