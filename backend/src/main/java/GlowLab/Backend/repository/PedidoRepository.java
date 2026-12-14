package GlowLab.Backend.repository;

import GlowLab.Backend.entity.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Pedidos con su venta y cliente (JOIN FETCH). */
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    String CON_VENTA = "SELECT p FROM Pedido p JOIN FETCH p.venta v JOIN FETCH v.cliente c";
    String ORDEN = " ORDER BY v.fechaVenta DESC, p.idPedido DESC";

    @Query(CON_VENTA + " WHERE p.codigoSeguimiento = :codigo")
    Optional<Pedido> buscarPorCodigo(@Param("codigo") String codigo);

    @Query(CON_VENTA + " WHERE p.idPedido = :id")
    Optional<Pedido> buscarPorId(@Param("id") Integer idPedido);

    @Query(CON_VENTA + " WHERE v.idVenta = :idVenta")
    Optional<Pedido> buscarPorVenta(@Param("idVenta") Integer idVenta);

    @Query(CON_VENTA + " WHERE c.idCliente = :idCliente" + ORDEN)
    List<Pedido> listarDeCliente(@Param("idCliente") Integer idCliente);

    @Query(CON_VENTA + ORDEN)
    List<Pedido> listarTodos();

    @Query(CON_VENTA + " WHERE p.estado NOT IN :estados" + ORDEN)
    List<Pedido> listarExcepto(@Param("estados") Collection<String> estados);

    @Query(CON_VENTA + " WHERE p.estado = :estado" + ORDEN)
    List<Pedido> listarPorEstado(@Param("estado") String estado);

    boolean existsByCodigoSeguimiento(String codigoSeguimiento);

    long countByEstadoNotIn(Collection<String> estados);

    List<Pedido> findByVentaClienteIdCliente(Integer idCliente);
}
