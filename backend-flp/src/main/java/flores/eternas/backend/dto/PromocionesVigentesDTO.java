package flores.eternas.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PromocionesVigentesDTO {
    private DescuentoDTO descuento;
    private DomicilioGratisDTO domicilioGratis;
}
