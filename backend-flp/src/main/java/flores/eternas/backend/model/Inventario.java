package flores.eternas.backend.model;

import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.model.enums.TipoInsumo;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "inventario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@AttributeOverride(name = "id", column = @Column(name = "id_inventario"))
public class Inventario extends AbstractEntity {

    @Column(name = "nombre_inventario")
    private String nombreInventario;

    @Column(name = "descripcion_inventario")
    private String descripcionInventario;

    @Column(precision = 12, scale = 3)
    private BigDecimal stock;

    @Column(name = "precio_costo")
    private BigDecimal precioCosto;

    @Column(name = "precio_venta", precision = 12, scale = 2)
    private BigDecimal precioVenta;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidad_medida", nullable = false, length = 30)
    private UnidadMedida unidadMedida = UnidadMedida.UNIDAD;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoInsumo tipo = TipoInsumo.INSUMO;

    @Enumerated(EnumType.STRING)
    private Estado estado;

    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "id_categoria")
    private CategoriaObjeto categoria;
}

