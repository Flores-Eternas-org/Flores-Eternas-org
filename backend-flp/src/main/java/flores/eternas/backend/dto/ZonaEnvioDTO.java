package flores.eternas.backend.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZonaEnvioDTO {
    private Long id;
    private String barrio;
    private String ciudad;
    private BigDecimal precioDomicilio;
    private boolean activo;
}
