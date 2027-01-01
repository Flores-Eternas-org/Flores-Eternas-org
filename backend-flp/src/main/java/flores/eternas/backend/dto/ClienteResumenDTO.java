package flores.eternas.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClienteResumenDTO {
    private String email;
    private String nombre;
    private String cedula;
    private String telefono;
    private String direccion;
    private long totalPedidos;
    private long pedidosPagados;
    private BigDecimal totalGastado;
    private BigDecimal ticketPromedio;
    private LocalDateTime primeraCompra;
    private LocalDateTime ultimaCompra;
}
