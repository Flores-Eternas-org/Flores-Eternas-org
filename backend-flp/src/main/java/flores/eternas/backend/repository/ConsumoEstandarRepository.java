package flores.eternas.backend.repository;

import flores.eternas.backend.model.ConsumoEstandar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio de insumos usados por ramos de catalogo.
 *
 * @author santiago
 */
@Repository
public interface ConsumoEstandarRepository extends JpaRepository<ConsumoEstandar, Long> {

    List<ConsumoEstandar> findByRamoId(Long ramoId);

    List<ConsumoEstandar> findByRamoIdAndActivoTrue(Long ramoId);

    @Query("SELECT c FROM ConsumoEstandar c JOIN FETCH c.ramo r " +
            "WHERE c.activo = true AND c.inventarioInsumo.id = :insumoId")
    List<ConsumoEstandar> findActivosPorInsumo(@Param("insumoId") Long insumoId);
}
