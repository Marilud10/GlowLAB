package GlowLab.Backend.repository;

import GlowLab.Backend.dto.CategoriaDTO;
import GlowLab.Backend.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

    Optional<Categoria> findByNombre(String nombre);

    List<Categoria> findAllByOrderByIdCategoriaAsc();

    boolean existsByNombreAndIdCategoriaNot(String nombre, Integer idExcluido);

    boolean existsByPrefijoAndIdCategoriaNot(String prefijo, Integer idExcluido);

    /**
     * El "autoincrement" del código: sube el contador de la categoría DENTRO de la base de datos.
     * MySQL bloquea la fila hasta que termina la transacción, así que dos tonos creados a la vez
     * nunca reciben el mismo número.
     */
    @Modifying
    @Query("UPDATE Categoria c SET c.ultimoCodigo = c.ultimoCodigo + 1 WHERE c.idCategoria = :id")
    int incrementarCodigo(@Param("id") Integer idCategoria);

    /** Lee el contador directo de la base (no del objeto en memoria). */
    @Query("SELECT c.ultimoCodigo FROM Categoria c WHERE c.idCategoria = :id")
    int ultimoCodigo(@Param("id") Integer idCategoria);

    /** Códigos de los tonos que ya tiene la categoría (para arrancar el contador donde va). */
    @Query("SELECT v.codigoSku FROM VarianteProducto v WHERE v.producto.categoria.idCategoria = :id")
    List<String> codigosDeLaCategoria(@Param("id") Integer idCategoria);

    /** Categorías con su ícono y cuántos productos visibles tienen (LEFT JOIN + GROUP BY). */
    @Query("""
            SELECT new GlowLab.Backend.dto.CategoriaDTO(c.idCategoria, c.nombre, c.icono, c.prefijo, COUNT(p))
            FROM Categoria c LEFT JOIN c.productos p ON p.activo = TRUE
            GROUP BY c.idCategoria, c.nombre, c.icono, c.prefijo
            ORDER BY c.idCategoria""")
    List<CategoriaDTO> listarConTotales();
}
