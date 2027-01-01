package flores.eternas.backend.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClienteDetalleDTO {
    private ClienteResumenDTO cliente;
    private List<PedidoResponseDTO> pedidos;
}
