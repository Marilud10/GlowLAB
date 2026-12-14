package GlowLab.Backend.repository;

import GlowLab.Backend.entity.DetalleVenta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DetalleVentaRepository extends JpaRepository<DetalleVenta, Integer> {

    @Query("""
            SELECT d FROM DetalleVenta d JOIN FETCH d.variante vp JOIN FETCH vp.producto
            WHERE d.venta.idVenta = :idVenta ORDER BY d.idDetalle""")
    List<DetalleVenta> detallesDeVenta(@Param("idVenta") Integer idVenta);

    boolean existsByVarianteIdVariante(Integer idVariante);

    boolean existsByVarianteProductoIdProducto(Integer idProducto);

    /** Unidades vendidas por tono (GROUP BY). */
    @Query("SELECT d.variante.idVariante, SUM(d.cantidad) FROM DetalleVenta d GROUP BY d.variante.idVariante")
    List<Object[]> vendidosPorVariante();

    @Query("SELECT COALESCE(SUM(d.cantidad), 0) FROM DetalleVenta d WHERE d.variante.idVariante = :idVariante")
    long vendidosDe(@Param("idVariante") Integer idVariante);

    @Query("SELECT COALESCE(SUM(d.cantidad), 0) FROM DetalleVenta d WHERE d.venta.idVenta = :idVenta")
    long articulosDeVenta(@Param("idVenta") Integer idVenta);

    @Query("SELECT DISTINCT d.variante.idVariante FROM DetalleVenta d WHERE d.venta.idVenta = :idVenta")
    List<Integer> variantesDeVenta(@Param("idVenta") Integer idVenta);

    List<DetalleVenta> findByVentaIdVenta(Integer idVenta);
}
