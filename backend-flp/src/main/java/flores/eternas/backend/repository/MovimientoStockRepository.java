package flores.eternas.backend.repository;

import flores.eternas.backend.model.MovimientoStock;
import flores.eternas.backend.model.enums.TipoMovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {

    List<MovimientoStock> findByTipoAndFechaBetween(TipoMovimientoStock tipo, LocalDateTime desde, LocalDateTime hasta);

    List<MovimientoStock> findByInventarioIdOrderByFechaDesc(Long inventarioId);
}
