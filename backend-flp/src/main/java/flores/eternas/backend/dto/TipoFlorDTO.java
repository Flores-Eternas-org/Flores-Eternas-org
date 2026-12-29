package flores.eternas.backend.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class TipoFlorDTO {

    private Long id;
    private String descripcionFlor;
    private BigDecimal precioUnidad;
    private BigDecimal porcentajePorMayor;
    private String icono;
    private String iconoColor;
    private List<TipoFlorPrecioDTO> precios;

    public TipoFlorDTO(Long id, String descripcionFlor, BigDecimal precioUnidad, BigDecimal porcentajePorMayor, String icono, String iconoColor) {
        this(id, descripcionFlor, precioUnidad, porcentajePorMayor, icono, iconoColor, List.of());
    }

    public TipoFlorDTO(Long id, String descripcionFlor, BigDecimal precioUnidad, BigDecimal porcentajePorMayor, String icono, String iconoColor, List<TipoFlorPrecioDTO> precios) {
        this.id = id;
        this.descripcionFlor = descripcionFlor;
        this.precioUnidad = precioUnidad;
        this.porcentajePorMayor = porcentajePorMayor;
        this.icono = icono;
        this.iconoColor = iconoColor;
        this.precios = precios != null ? precios : List.of();
    }
}
