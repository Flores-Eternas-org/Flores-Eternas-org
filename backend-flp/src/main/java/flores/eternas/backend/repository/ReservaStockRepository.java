package flores.eternas.backend.repository;

import flores.eternas.backend.model.ReservaStock;
import flores.eternas.backend.model.enums.EstadoReserva;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de reservas de stock con consultas de agregación y bloqueo pesimista.
 * @author santiago
 */
@Repository
public interface ReservaStockRepository extends JpaRepository<ReservaStock, Long> {

    @Query("SELECT COALESCE(SUM(r.cantidad), 0) FROM ReservaStock r " +
            "WHERE r.ramo.id = :ramoId AND r.estado = :estado AND r.fechaExpiracion > :ahora")
    Long sumarCantidadActivaPorRamo(@Param("ramoId") Long ramoId,
                                    @Param("estado") EstadoReserva estado,
                                    @Param("ahora") Instant ahora);

    @Query("SELECT r.ramo.id, COALESCE(SUM(r.cantidad), 0) FROM ReservaStock r " +
            "WHERE r.ramo.id IN :ramoIds AND r.estado = :estado AND r.fechaExpiracion > :ahora " +
            "GROUP BY r.ramo.id")
    List<Object[]> sumarCantidadesActivasPorRamos(@Param("ramoIds") Collection<Long> ramoIds,
                                                  @Param("estado") EstadoReserva estado,
                                                  @Param("ahora") Instant ahora);

    Optional<ReservaStock> findByPedidoIdAndRamoId(Long pedidoId, Long ramoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReservaStock r WHERE r.pedido.id = :pedidoId ORDER BY r.ramo.id ASC")
    List<ReservaStock> findByPedidoIdForUpdate(@Param("pedidoId") Long pedidoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReservaStock r WHERE r.id = :id")
    Optional<ReservaStock> findByIdForUpdate(@Param("id") Long id);

    List<ReservaStock> findByPedidoIdOrderByRamoIdAsc(Long pedidoId);

    @Query("SELECT r FROM ReservaStock r WHERE r.estado = :estado AND r.fechaExpiracion <= :ahora")
    List<ReservaStock> findVencidas(@Param("estado") EstadoReserva estado, @Param("ahora") Instant ahora);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE ReservaStock r SET r.estado = :nuevoEstado, r.fechaResolucion = :ahora, r.motivo = :motivo " +
            "WHERE r.estado = :estadoActual AND r.fechaExpiracion <= :ahora")
    int expirarVencidas(@Param("nuevoEstado") EstadoReserva nuevoEstado,
                        @Param("estadoActual") EstadoReserva estadoActual,
                        @Param("ahora") Instant ahora,
                        @Param("motivo") String motivo);
}
