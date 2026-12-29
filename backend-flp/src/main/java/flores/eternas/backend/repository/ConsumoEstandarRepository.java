package flores.eternas.backend.repository;

import flores.eternas.backend.model.ConsumoEstandar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio de reglas de consumo de insumos.
 * @author santiago
 */
@Repository
public interface ConsumoEstandarRepository extends JpaRepository<ConsumoEstandar, Long> {

    List<ConsumoEstandar> findByActivoTrue();

    List<ConsumoEstandar> findByActivoTrueAndTipoFlorId(Long tipoFlorId);

    List<ConsumoEstandar> findByActivoTrueAndRamoId(Long ramoId);

    List<ConsumoEstandar> findByActivoTrueAndInventarioAdicionId(Long inventarioAdicionId);

    List<ConsumoEstandar> findByActivoTrueAndBasePersonalizadoTrue();

    List<ConsumoEstandar> findByTipoFlorId(Long tipoFlorId);

    List<ConsumoEstandar> findByRamoId(Long ramoId);

    List<ConsumoEstandar> findByInventarioAdicionId(Long inventarioAdicionId);

    List<ConsumoEstandar> findByBasePersonalizadoTrue();

    boolean existsByActivoTrueAndInventarioInsumoId(Long inventarioInsumoId);

    boolean existsByActivoTrueAndInventarioAdicionId(Long inventarioAdicionId);
}
