package flores.eternas.backend.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Registro de eventos Wompi procesados para garantizar idempotencia.
 * @author santiago
 */
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "evento_wompi",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_evento_wompi_event_id", columnNames = "event_id"),
                @UniqueConstraint(name = "uk_evento_wompi_transaccion_estado", columnNames = {"transaction_id", "estado"})
        })
@AttributeOverride(name = "id", column = @Column(name = "id_evento_wompi"))
public class EventoWompi extends AbstractEntity {

    @Column(name = "event_id", nullable = false, length = 128)
    private String eventId;

    @Column(name = "transaction_id", nullable = false, length = 128)
    private String transactionId;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(length = 150)
    private String referencia;

    @Column(name = "monto_centavos")
    private Long montoCentavos;

    @Column(length = 10)
    private String moneda;

    @Column(name = "pedido_id")
    private Long pedidoId;

    @Column(name = "procesado_en", nullable = false)
    private Instant procesadoEn;

    @Column(name = "payload_resumen", length = 1000)
    private String payloadResumen;
}
