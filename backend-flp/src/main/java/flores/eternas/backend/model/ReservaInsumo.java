package flores.eternas.backend.model;

import flores.eternas.backend.model.enums.EstadoReserva;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Reserva temporal de cantidad de un insumo para un pedido pendiente de pago.
 * @author santiago
 */
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "reserva_insumo",
        uniqueConstraints = @UniqueConstraint(name = "uk_reserva_insumo_pedido_inventario", columnNames = {"pedido_id", "inventario_id"}),
        indexes = {
                @Index(name = "idx_reserva_insumo_estado_expiracion", columnList = "estado, fecha_expiracion"),
                @Index(name = "idx_reserva_insumo_inventario_estado", columnList = "inventario_id, estado")
        })
@AttributeOverride(name = "id", column = @Column(name = "id_reserva_insumo"))
public class ReservaInsumo extends AbstractEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventario_id", nullable = false)
    private Inventario inventario;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    @Column(name = "costo_unitario", precision = 12, scale = 2)
    private BigDecimal costoUnitario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado = EstadoReserva.ACTIVA;

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_expiracion", nullable = false)
    private Instant fechaExpiracion;

    @Column(name = "fecha_resolucion")
    private Instant fechaResolucion;

    @Column(length = 255)
    private String motivo;

    @Version
    private Long version;
}
