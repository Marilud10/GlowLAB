package GlowLab.Backend.repository;

import GlowLab.Backend.entity.Devolucion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DevolucionRepository extends JpaRepository<Devolucion, Integer> {

    String CON_PEDIDO = "SELECT d FROM Devolucion d JOIN FETCH d.pedido p JOIN FETCH d.cliente c";

    @Query(CON_PEDIDO + " ORDER BY d.fechaSolicitud DESC")
    List<Devolucion> listarTodas();

    @Query(CON_PEDIDO + " WHERE d.estado = :estado ORDER BY d.fechaSolicitud DESC")
    List<Devolucion> listarPorEstado(@Param("estado") String estado);

    @Query(CON_PEDIDO + " WHERE c.idCliente = :idCliente ORDER BY d.fechaSolicitud DESC")
    List<Devolucion> listarDeCliente(@Param("idCliente") Integer idCliente);

    @Query(CON_PEDIDO + " WHERE d.idDevolucion = :id")
    Optional<Devolucion> buscar(@Param("id") Integer idDevolucion);

    long countByEstadoIn(Collection<String> estados);

    List<Devolucion> findByClienteIdCliente(Integer idCliente);
}
