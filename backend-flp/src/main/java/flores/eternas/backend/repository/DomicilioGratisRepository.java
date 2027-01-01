package flores.eternas.backend.repository;

import flores.eternas.backend.model.DomicilioGratis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DomicilioGratisRepository extends JpaRepository<DomicilioGratis, Long> {

    List<DomicilioGratis> findAllByOrderByFechaInicioDescIdDesc();

    Optional<DomicilioGratis> findFirstByActivoTrueAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByIdDesc(
            LocalDate fecha, LocalDate fecha2);

    List<DomicilioGratis> findByActivoTrue();
}
