package flores.eternas.backend.repository;

import flores.eternas.backend.model.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    Optional<Pedido> findByPagoToken(String pagoToken);
    Optional<Pedido> findByReferenciaTransaccion(String referenciaTransaccion);
    List<Pedido> findAllByOrderByFechaCreacionDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.id = :id")
    Optional<Pedido> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.referenciaTransaccion = :referencia")
    Optional<Pedido> findByReferenciaTransaccionForUpdate(@Param("referencia") String referencia);
}
