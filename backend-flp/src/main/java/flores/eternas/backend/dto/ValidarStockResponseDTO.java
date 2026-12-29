package flores.eternas.backend.dto;

import java.util.List;

import flores.eternas.backend.exception.StockInsuficienteException;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resultado de la revalidación pública de stock de un carrito.
 * @author santiago
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ValidarStockResponseDTO {

    private boolean disponible;
    private List<StockInsuficienteException.DetalleStockInsuficiente> conflictos;
}
