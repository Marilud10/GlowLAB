package GlowLab.Backend.repository;

import GlowLab.Backend.dto.CategoriaDTO;
import GlowLab.Backend.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

    Optional<Categoria> findByNombre(String nombre);

    List<Categoria> findAllByOrderByIdCategoriaAsc();

    boolean existsByNombreAndIdCategoriaNot(String nombre, Integer idExcluido);

    /** Categorías con su ícono y cuántos productos visibles tienen (LEFT JOIN + GROUP BY). */
    @Query("""
            SELECT new GlowLab.Backend.dto.CategoriaDTO(c.idCategoria, c.nombre, c.icono, COUNT(p))
            FROM Categoria c LEFT JOIN c.productos p ON p.activo = TRUE
            GROUP BY c.idCategoria, c.nombre, c.icono
            ORDER BY c.idCategoria""")
    List<CategoriaDTO> listarConTotales();
}
