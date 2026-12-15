package GlowLab.Backend.repository;

import GlowLab.Backend.dto.MarcaDTO;
import GlowLab.Backend.entity.Marca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MarcaRepository extends JpaRepository<Marca, Integer> {

    Optional<Marca> findByNombre(String nombre);

    List<Marca> findAllByOrderByNombreAsc();

    boolean existsByNombreAndIdMarcaNot(String nombre, Integer idExcluido);

    /** Marcas con cuántos productos tiene cada una (LEFT JOIN + GROUP BY), en orden alfabético. */
    @Query("""
            SELECT new GlowLab.Backend.dto.MarcaDTO(m.idMarca, m.nombre, COUNT(p))
            FROM Marca m LEFT JOIN m.productos p
            GROUP BY m.idMarca, m.nombre
            ORDER BY m.nombre""")
    List<MarcaDTO> listarConTotales();
}
