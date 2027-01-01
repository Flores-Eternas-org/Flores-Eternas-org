package flores.eternas.backend.repository;

import flores.eternas.backend.model.ConfiguracionTienda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConfiguracionTiendaRepository extends JpaRepository<ConfiguracionTienda, Long> {
    Optional<ConfiguracionTienda> findFirstByOrderByIdAsc();
}
