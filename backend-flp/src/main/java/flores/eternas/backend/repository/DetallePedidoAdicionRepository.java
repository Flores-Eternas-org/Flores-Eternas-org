package flores.eternas.backend.repository;

import flores.eternas.backend.model.DetallePedidoAdicion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio de adiciones persistidas por detalle de pedido.
 * @author santiago
 */
@Repository
public interface DetallePedidoAdicionRepository extends JpaRepository<DetallePedidoAdicion, Long> {

    List<DetallePedidoAdicion> findByDetallePedidoIdOrderByIdAsc(Long detallePedidoId);
}
