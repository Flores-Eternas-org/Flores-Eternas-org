package flores.eternas.backend.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Color disponible para un ramo de catalogo.
 * @author santiago
 */
@Entity
@Table(name = "ramo_color", uniqueConstraints = @UniqueConstraint(
        name = "uq_ramo_color", columnNames = {"id_ramo", "id_color_flor"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@AttributeOverride(name = "id", column = @Column(name = "id_ramo_color"))
public class RamoColor extends AbstractEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ramo", nullable = false)
    private Ramo ramo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_color_flor", nullable = false)
    private ColorFlor colorFlor;
}
