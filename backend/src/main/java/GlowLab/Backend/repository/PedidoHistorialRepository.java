package GlowLab.Backend.repository;

import GlowLab.Backend.entity.PedidoHistorial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PedidoHistorialRepository extends JpaRepository<PedidoHistorial, Integer> {

    List<PedidoHistorial> findByPedidoIdPedidoOrderByFechaAscIdHistorialAsc(Integer idPedido);

    @Query("SELECT MAX(h.fecha) FROM PedidoHistorial h WHERE h.pedido.idPedido = :id AND h.estado = 'ENTREGADO'")
    LocalDateTime fechaEntrega(@Param("id") Integer idPedido);
}
