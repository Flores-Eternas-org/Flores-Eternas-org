package flores.eternas.backend.repository;

import flores.eternas.backend.model.DescuentoGlobal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DescuentoGlobalRepository extends JpaRepository<DescuentoGlobal, Long> {

    List<DescuentoGlobal> findAllByOrderByFechaInicioDescIdDesc();

    Optional<DescuentoGlobal> findFirstByActivoTrueAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByIdDesc(
            LocalDate fecha, LocalDate fecha2);

    List<DescuentoGlobal> findByActivoTrue();
}
