package GlowLab.Backend.repository;

import GlowLab.Backend.entity.AlertaStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AlertaStockRepository extends JpaRepository<AlertaStock, Integer> {

    String CON_VARIANTE = "SELECT a FROM AlertaStock a JOIN FETCH a.variante v JOIN FETCH v.producto";

    @Query(CON_VARIANTE + " ORDER BY a.atendida, a.fechaAlerta DESC")
    List<AlertaStock> listarTodas();

    @Query(CON_VARIANTE + " WHERE a.atendida = :atendida ORDER BY a.atendida, a.fechaAlerta DESC")
    List<AlertaStock> listarPorEstado(@Param("atendida") boolean atendida);

    long countByAtendidaFalse();

    boolean existsByVarianteIdVarianteAndAtendidaFalse(Integer idVariante);

    /** Al reponer stock por encima del mínimo, las alertas pendientes de esa variante se atienden. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE AlertaStock a SET a.atendida = TRUE WHERE a.variante.idVariante = :id AND a.atendida = FALSE")
    int atenderDeVariante(@Param("id") Integer idVariante);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM AlertaStock a WHERE a.variante.idVariante = :id")
    int eliminarDeVariante(@Param("id") Integer idVariante);
}
