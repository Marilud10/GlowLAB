package GlowLab.Backend.repository;

import GlowLab.Backend.entity.VarianteProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Tonos de producto: JOIN FETCH con producto, marca y categoría; bloqueo FOR UPDATE y actualizaciones de stock. */
public interface VarianteProductoRepository extends JpaRepository<VarianteProducto, Integer> {

    String CON_PRODUCTO = """
            SELECT v FROM VarianteProducto v
            JOIN FETCH v.producto p JOIN FETCH p.marca m JOIN FETCH p.categoria c""";

    @Query(CON_PRODUCTO + " ORDER BY c.nombre, p.nombre, v.tono")
    List<VarianteProducto> listarTodas();

    @Query(CON_PRODUCTO + " WHERE p.activo = TRUE ORDER BY c.nombre, p.nombre, v.tono")
    List<VarianteProducto> listarActivas();

    @Query(CON_PRODUCTO + " WHERE v.idVariante = :id")
    Optional<VarianteProducto> buscarConProducto(@Param("id") Integer idVariante);

    @Query(CON_PRODUCTO + " WHERE v.idVariante IN :ids")
    List<VarianteProducto> buscarConProducto(@Param("ids") List<Integer> ids);

    boolean existsByCodigoSku(String codigoSku);

    Optional<VarianteProducto> findByCodigoSku(String codigoSku);

    long countByProductoIdProducto(Integer idProducto);

    List<VarianteProducto> findByProductoIdProducto(Integer idProducto);

    /** Bloquea la fila (SELECT ... FOR UPDATE) dentro de la transacción y devuelve el stock real. */
    @Query(value = "SELECT stock_actual FROM variantes_producto WHERE id_variante = :id FOR UPDATE", nativeQuery = true)
    Integer stockBloqueando(@Param("id") Integer idVariante);

    /**
     * Kit Top Ventas: el tono más vendido de cada categoría (subconsulta correlacionada con LIMIT 1).
     * Si aún no hay ventas se ordenan por precio para que el kit siempre tenga piezas.
     */
    @Query(value = """
            SELECT v.id_variante
            FROM variantes_producto v
            JOIN productos p ON p.id_producto = v.id_producto
            LEFT JOIN (SELECT id_variante, SUM(cantidad) AS vendidos FROM detalle_venta GROUP BY id_variante) tv
                   ON tv.id_variante = v.id_variante
            WHERE p.activo = TRUE AND v.stock_actual > 0
              AND v.id_variante = (
                  SELECT v2.id_variante
                  FROM variantes_producto v2
                  JOIN productos p2 ON p2.id_producto = v2.id_producto
                  LEFT JOIN (SELECT id_variante, SUM(cantidad) AS vendidos
                             FROM detalle_venta GROUP BY id_variante) t2
                         ON t2.id_variante = v2.id_variante
                  WHERE p2.id_categoria = p.id_categoria
                    AND p2.activo = TRUE AND v2.stock_actual > 0
                  ORDER BY COALESCE(t2.vendidos, 0) DESC, v2.precio DESC, v2.id_variante
                  LIMIT 1
              )
            ORDER BY COALESCE(tv.vendidos, 0) DESC, v.precio DESC
            LIMIT :limite""", nativeQuery = true)
    List<Integer> idsTopVentas(@Param("limite") int limite);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE VarianteProducto v SET v.stockActual = v.stockActual + :cantidad WHERE v.idVariante = :id")
    int reponerStock(@Param("id") Integer idVariante, @Param("cantidad") int cantidad);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE VarianteProducto v SET v.stockActual = :stock WHERE v.idVariante = :id")
    int fijarStock(@Param("id") Integer idVariante, @Param("stock") int stock);

    /** Devuelve al inventario las unidades de una venta (al cancelar un pedido). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE variantes_producto v
            JOIN (SELECT id_variante, SUM(cantidad) AS c FROM detalle_venta WHERE id_venta = :idVenta GROUP BY id_variante) d
              ON d.id_variante = v.id_variante
            SET v.stock_actual = v.stock_actual + d.c""", nativeQuery = true)
    int restaurarStockVenta(@Param("idVenta") Integer idVenta);

    /** Devuelve al inventario las unidades de una devolución aprobada. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE variantes_producto v
            JOIN (SELECT dv.id_variante, SUM(di.cantidad) AS c
                  FROM devolucion_items di JOIN detalle_venta dv ON dv.id_detalle = di.id_detalle
                  WHERE di.id_devolucion = :idDevolucion GROUP BY dv.id_variante) x ON x.id_variante = v.id_variante
            SET v.stock_actual = v.stock_actual + x.c""", nativeQuery = true)
    int reingresarStockDevolucion(@Param("idDevolucion") Integer idDevolucion);
}
