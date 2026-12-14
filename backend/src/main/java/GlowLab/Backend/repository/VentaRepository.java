package GlowLab.Backend.repository;

import GlowLab.Backend.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Integer> {

    @Query("SELECT v FROM Venta v JOIN FETCH v.cliente ORDER BY v.fechaVenta DESC")
    List<Venta> listarConCliente();

    @Query("SELECT v FROM Venta v JOIN FETCH v.cliente WHERE v.idVenta = :id")
    Optional<Venta> buscarConCliente(@Param("id") Integer idVenta);

    long countByClienteIdCliente(Integer idCliente);

    List<Venta> findByClienteIdCliente(Integer idCliente);

    /** Cantidad de compras por cliente (para el listado del admin). */
    @Query("SELECT v.cliente.idCliente, COUNT(v) FROM Venta v GROUP BY v.cliente.idCliente")
    List<Object[]> comprasPorCliente();
}
