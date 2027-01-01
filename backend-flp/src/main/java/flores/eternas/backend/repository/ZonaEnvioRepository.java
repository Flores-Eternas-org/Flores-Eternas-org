package flores.eternas.backend.repository;

import flores.eternas.backend.model.ZonaEnvio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ZonaEnvioRepository extends JpaRepository<ZonaEnvio, Long> {
    List<ZonaEnvio> findByCiudadIgnoreCaseAndActivoTrueOrderByBarrioAsc(String ciudad);
    List<ZonaEnvio> findAllByOrderByBarrioAsc();
    Optional<ZonaEnvio> findByBarrioIgnoreCase(String barrio);
    Optional<ZonaEnvio> findByCiudadIgnoreCaseAndBarrioIgnoreCase(String ciudad, String barrio);
}
