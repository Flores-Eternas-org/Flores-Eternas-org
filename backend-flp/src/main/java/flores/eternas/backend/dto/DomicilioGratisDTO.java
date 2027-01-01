package flores.eternas.backend.dto;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DomicilioGratisDTO {
    private Long id;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private boolean activo;
    private String descripcion;
}
