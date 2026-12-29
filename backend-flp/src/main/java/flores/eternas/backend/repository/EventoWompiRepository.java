package flores.eternas.backend.repository;

import flores.eternas.backend.model.EventoWompi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositorio de eventos Wompi procesados.
 * @author santiago
 */
@Repository
public interface EventoWompiRepository extends JpaRepository<EventoWompi, Long> {
    boolean existsByEventId(String eventId);
    boolean existsByTransactionIdAndEstado(String transactionId, String estado);
}
