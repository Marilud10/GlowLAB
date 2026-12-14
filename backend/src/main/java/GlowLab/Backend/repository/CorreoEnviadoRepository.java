package GlowLab.Backend.repository;

import GlowLab.Backend.entity.CorreoEnviado;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CorreoEnviadoRepository extends JpaRepository<CorreoEnviado, Integer> {

    /** Últimos correos de un cliente (Pageable limita la cantidad). */
    List<CorreoEnviado> findByClienteIdClienteOrderByFechaDescIdCorreoDesc(Integer idCliente, Pageable pagina);

    /** Últimos correos enviados para el panel del admin. */
    @Query("SELECT ce FROM CorreoEnviado ce LEFT JOIN FETCH ce.cliente ORDER BY ce.fecha DESC, ce.idCorreo DESC")
    List<CorreoEnviado> recientes(Pageable pagina);

    /** true si ya se le avisó a ese cliente sobre esa variante en las últimas 24 horas. */
    @Query(value = """
            SELECT COUNT(*) > 0 FROM correos_enviados
            WHERE id_cliente = :idCliente AND id_variante = :idVariante AND fecha > (NOW() - INTERVAL 1 DAY)""",
            nativeQuery = true)
    long avisoReciente(@Param("idCliente") Integer idCliente, @Param("idVariante") Integer idVariante);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM CorreoEnviado ce WHERE ce.cliente.idCliente = :id")
    int eliminarDeCliente(@Param("id") Integer idCliente);
}
