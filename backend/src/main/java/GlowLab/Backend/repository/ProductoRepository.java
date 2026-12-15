package GlowLab.Backend.repository;

import GlowLab.Backend.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    Optional<Producto> findFirstByNombreAndMarcaIdMarca(String nombre, Integer idMarca);

    List<Producto> findByNombre(String nombre);

    long countByCategoriaIdCategoria(Integer idCategoria);

    long countByMarcaIdMarca(Integer idMarca);
}
