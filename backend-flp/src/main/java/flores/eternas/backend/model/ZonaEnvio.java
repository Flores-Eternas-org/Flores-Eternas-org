package flores.eternas.backend.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "zona_envio")
@AttributeOverride(name = "id", column = @Column(name = "id_zona_envio"))
public class ZonaEnvio extends AbstractEntity {

    @Column(nullable = false, length = 120)
    private String barrio;

    @Column(nullable = false, length = 80)
    private String ciudad = "Palmira";

    @Column(name = "precio_domicilio", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioDomicilio;

    @Column(nullable = false)
    private boolean activo = true;
}
