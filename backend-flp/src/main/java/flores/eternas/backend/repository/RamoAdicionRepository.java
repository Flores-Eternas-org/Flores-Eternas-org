package flores.eternas.backend.repository;

import flores.eternas.backend.model.RamoAdicion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio de adiciones opcionales configuradas para ramos de catalogo.
 * @author santiago
 */
@Repository
public interface RamoAdicionRepository extends JpaRepository<RamoAdicion, Long> {

    List<RamoAdicion> findByRamoId(Long ramoId);

    @Query("SELECT ra FROM RamoAdicion ra JOIN FETCH ra.inventario WHERE ra.ramo.id = :ramoId ORDER BY ra.inventario.nombreInventario")
    List<RamoAdicion> findByRamoIdWithInventario(@Param("ramoId") Long ramoId);

    boolean existsByRamoIdAndInventarioId(Long ramoId, Long inventarioId);
}
