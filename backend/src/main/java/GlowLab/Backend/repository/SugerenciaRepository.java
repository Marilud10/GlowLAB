package GlowLab.Backend.repository;

import GlowLab.Backend.entity.Sugerencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SugerenciaRepository extends JpaRepository<Sugerencia, Integer> {

    List<Sugerencia> findAllByOrderByFechaDescIdSugerenciaDesc();

    List<Sugerencia> findByEstadoOrderByFechaDescIdSugerenciaDesc(String estado);

    List<Sugerencia> findByClienteIdClienteOrderByFechaDesc(Integer idCliente);

    long countByEstado(String estado);

    /** Al eliminar un cliente sus mensajes se conservan como anónimos. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Sugerencia s SET s.cliente = NULL WHERE s.cliente.idCliente = :id")
    int desvincularCliente(@Param("id") Integer idCliente);
}
