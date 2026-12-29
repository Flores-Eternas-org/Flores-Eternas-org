package flores.eternas.backend.repository;

import flores.eternas.backend.model.ReservaInsumo;
import flores.eternas.backend.model.enums.EstadoReserva;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de reservas de insumos con agregaciones y bloqueo pesimista.
 * @author santiago
 */
@Repository
public interface ReservaInsumoRepository extends JpaRepository<ReservaInsumo, Long> {

    @Query("SELECT COALESCE(SUM(r.cantidad), 0) FROM ReservaInsumo r " +
            "WHERE r.inventario.id = :inventarioId AND r.estado = :estado AND r.fechaExpiracion > :ahora")
    BigDecimal sumarCantidadActivaPorInsumo(@Param("inventarioId") Long inventarioId,
                                            @Param("estado") EstadoReserva estado,
                                            @Param("ahora") Instant ahora);

    @Query("SELECT r.inventario.id, COALESCE(SUM(r.cantidad), 0) FROM ReservaInsumo r " +
            "WHERE r.inventario.id IN :inventarioIds AND r.estado = :estado AND r.fechaExpiracion > :ahora " +
            "GROUP BY r.inventario.id")
    List<Object[]> sumarCantidadesActivasPorInsumos(@Param("inventarioIds") Collection<Long> inventarioIds,
                                                    @Param("estado") EstadoReserva estado,
                                                    @Param("ahora") Instant ahora);

    Optional<ReservaInsumo> findByPedidoIdAndInventarioId(Long pedidoId, Long inventarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReservaInsumo r WHERE r.pedido.id = :pedidoId ORDER BY r.inventario.id ASC")
    List<ReservaInsumo> findByPedidoIdForUpdate(@Param("pedidoId") Long pedidoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReservaInsumo r WHERE r.id = :id")
    Optional<ReservaInsumo> findByIdForUpdate(@Param("id") Long id);

    List<ReservaInsumo> findByPedidoIdOrderByInventarioIdAsc(Long pedidoId);

    boolean existsByInventarioIdAndEstado(Long inventarioId, EstadoReserva estado);

    @Query("SELECT r FROM ReservaInsumo r WHERE r.estado = :estado AND r.fechaExpiracion <= :ahora")
    List<ReservaInsumo> findVencidas(@Param("estado") EstadoReserva estado, @Param("ahora") Instant ahora);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE ReservaInsumo r SET r.estado = :nuevoEstado, r.fechaResolucion = :ahora, r.motivo = :motivo " +
            "WHERE r.estado = :estadoActual AND r.fechaExpiracion <= :ahora")
    int expirarVencidas(@Param("nuevoEstado") EstadoReserva nuevoEstado,
                        @Param("estadoActual") EstadoReserva estadoActual,
                        @Param("ahora") Instant ahora,
                        @Param("motivo") String motivo);
}
