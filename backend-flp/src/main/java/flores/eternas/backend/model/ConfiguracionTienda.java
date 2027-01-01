package flores.eternas.backend.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "configuracion_tienda")
@AttributeOverride(name = "id", column = @Column(name = "id_configuracion"))
public class ConfiguracionTienda extends AbstractEntity {

    @Column(name = "ventas_activas", nullable = false)
    private boolean ventasActivas = true;

    @Column(name = "mensaje_pausa", length = 300)
    private String mensajePausa;

    @Column(name = "actualizado_en")
    private LocalDateTime actualizadoEn;
}
