package cl.checkpoint.pedidos.repository;

import cl.checkpoint.pedidos.model.Pedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    /** Carga los detalles en la misma consulta (evita N+1 y LazyInitializationException). */
    @Override
    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findAll();

    @Override
    @EntityGraph(attributePaths = "detalles")
    Optional<Pedido> findById(Long id);

    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findByClienteIdOrderByIdDesc(Long clienteId);

    /** Actualiza solo la columna estado (no reescribe el pedido ni sus detalles). */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update Pedido p set p.estado = :estado where p.id = :id")
    int actualizarEstado(@Param("id") Long id, @Param("estado") String estado);
}
