package flores.eternas.backend.repository;

import flores.eternas.backend.model.PagoPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PagoPedidoRepository extends JpaRepository<PagoPedido, Long> {

    List<PagoPedido> findByFechaBetween(LocalDateTime desde, LocalDateTime hasta);

    List<PagoPedido> findByPedidoIdOrderByFechaAsc(Long pedidoId);
}
