package flores.eternas.backend.repository;

import flores.eternas.backend.model.TipoFlorPrecio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio de precios por cantidad de flores.
 * @author santiago
 */
@Repository
public interface TipoFlorPrecioRepository extends JpaRepository<TipoFlorPrecio, Long> {

    List<TipoFlorPrecio> findByTipoFlorIdOrderByCantidadAsc(Long tipoFlorId);

    void deleteByTipoFlorId(Long tipoFlorId);
}
