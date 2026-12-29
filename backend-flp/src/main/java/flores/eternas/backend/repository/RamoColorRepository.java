package flores.eternas.backend.repository;

import flores.eternas.backend.model.RamoColor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio de colores configurados para ramos de catalogo.
 * @author santiago
 */
@Repository
public interface RamoColorRepository extends JpaRepository<RamoColor, Long> {

    List<RamoColor> findByRamoId(Long ramoId);

    @Query("SELECT rc FROM RamoColor rc JOIN FETCH rc.colorFlor WHERE rc.ramo.id = :ramoId ORDER BY rc.colorFlor.descripcionColor")
    List<RamoColor> findByRamoIdWithColor(@Param("ramoId") Long ramoId);

    boolean existsByRamoIdAndColorFlorId(Long ramoId, Long colorFlorId);
}
