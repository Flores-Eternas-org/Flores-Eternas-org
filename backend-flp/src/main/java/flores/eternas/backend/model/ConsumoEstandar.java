package flores.eternas.backend.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Regla de consumo de un insumo del inventario para un ámbito de venta:
 * por unidad de tipo de flor, por ramo de catálogo, por adición o base de ramo personalizado.
 * @author santiago
 */
@Entity
@Table(name = "consumo_estandar", indexes = {
        @Index(name = "idx_consumo_insumo", columnList = "id_inventario_insumo"),
        @Index(name = "idx_consumo_activo", columnList = "activo"),
        @Index(name = "idx_consumo_flor", columnList = "id_tipo_flor"),
        @Index(name = "idx_consumo_ramo", columnList = "id_ramo"),
        @Index(name = "idx_consumo_adicion", columnList = "id_inventario_adicion")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@AttributeOverride(name = "id", column = @Column(name = "id_consumo_estandar"))
public class ConsumoEstandar extends AbstractEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_inventario_insumo", nullable = false)
    private Inventario inventarioInsumo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tipo_flor")
    private TipoFlor tipoFlor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ramo")
    private Ramo ramo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_inventario_adicion")
    private Inventario inventarioAdicion;

    @Column(name = "base_personalizado", nullable = false)
    private Boolean basePersonalizado = false;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    @Column(length = 255)
    private String descripcion;

    @Column(nullable = false)
    private Boolean activo = true;
}
