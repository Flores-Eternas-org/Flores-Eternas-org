package flores.eternas.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Precio unitario por cantidad de una flor.
 * @author santiago
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TipoFlorPrecioDTO {

    private Long id;
    private Integer cantidad;
    private BigDecimal precio;
}
