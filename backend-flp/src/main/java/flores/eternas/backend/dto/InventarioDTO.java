package flores.eternas.backend.dto;

import java.math.BigDecimal;
import java.util.List;

import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.model.enums.TipoInsumo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventarioDTO {

    private Long id;
    private String nombre;
    private String descripcion;
    private BigDecimal precioCosto;
    private BigDecimal precioVenta;
    private BigDecimal stock;
    private UnidadMedida unidadMedida;
    private BigDecimal stockReservado;
    private BigDecimal stockVendible;
    private boolean disponibleEfectivo;
    private Estado estado;
    private TipoInsumo tipo;
    private List<String> ramosQueUsan;
}

