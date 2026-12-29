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

import java.time.Instant;

/**
 * Reserva temporal de unidades de un ramo para un pedido pendiente de pago.
 * La restricción única evita reservas duplicadas al reintentar el pago.
 * @author santiago
 */
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "reserva_stock",
        uniqueConstraints = @UniqueConstraint(name = "uk_reserva_pedido_ramo", columnNames = {"pedido_id", "ramo_id"}),
        indexes = {
                @Index(name = "idx_reserva_estado_expiracion", columnList = "estado, fecha_expiracion"),
                @Index(name = "idx_reserva_ramo_estado", columnList = "ramo_id, estado")
        })
@AttributeOverride(name = "id", column = @Column(name = "id_reserva_stock"))
public class ReservaStock extends AbstractEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ramo_id", nullable = false)
    private Ramo ramo;

    @Column(nullable = false)
    private Integer cantidad;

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
