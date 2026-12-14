package GlowLab.Backend.repository;

import GlowLab.Backend.entity.DevolucionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DevolucionItemRepository extends JpaRepository<DevolucionItem, Integer> {

    @Query("""
            SELECT i FROM DevolucionItem i JOIN FETCH i.detalle d JOIN FETCH d.variante vp JOIN FETCH vp.producto
            WHERE i.devolucion.idDevolucion = :id ORDER BY i.idItem""")
    List<DevolucionItem> itemsDeDevolucion(@Param("id") Integer idDevolucion);

    /** Unidades ya devueltas (o en trámite) por cada detalle de una venta; no cuenta las rechazadas. */
    @Query("""
            SELECT i.detalle.idDetalle, SUM(i.cantidad) FROM DevolucionItem i
            WHERE i.detalle.venta.idVenta = :idVenta AND i.devolucion.estado <> 'RECHAZADA'
            GROUP BY i.detalle.idDetalle""")
    List<Object[]> devueltoPorDetalle(@Param("idVenta") Integer idVenta);
}
