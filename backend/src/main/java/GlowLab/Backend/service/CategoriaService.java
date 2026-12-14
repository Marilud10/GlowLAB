package GlowLab.Backend.service;

import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.CategoriaDTO;
import GlowLab.Backend.entity.Categoria;
import GlowLab.Backend.repository.CategoriaRepository;
import GlowLab.Backend.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/** Categorías del catálogo: el admin puede crear, renombrar, cambiar el ícono y eliminar. */
@Service
public class CategoriaService {

    /** Íconos SVG disponibles (categorías y avatares prediseñados). Deben existir también en app.js. */
    public static final Set<String> ICONOS = Set.of("labial", "brocha", "ojo", "gota", "esmalte", "perfume", "pincel",
            "espejo", "estrella", "corazon", "hoja", "sol", "girasol");

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDTO> categorias() {
        return categoriaRepository.listarConTotales();
    }

    @Transactional(readOnly = true)
    public List<String> nombres() {
        return categoriaRepository.findAllByOrderByIdCategoriaAsc().stream().map(Categoria::getNombre).toList();
    }

    /** Busca la categoría por nombre; si no existe la crea con el ícono por defecto. */
    @Transactional
    public Categoria obtenerOCrear(String nombre) {
        return categoriaRepository.findByNombre(nombre).orElseGet(() -> {
            Categoria c = new Categoria();
            c.setNombre(nombre);
            c.setIcono("estrella");
            return categoriaRepository.save(c);
        });
    }

    @Transactional
    public List<CategoriaDTO> crearCategoria(CategoriaDTO.Datos d) {
        String[] v = validarCategoria(d, 0);
        Categoria c = new Categoria();
        c.setNombre(v[0]);
        c.setIcono(v[1]);
        categoriaRepository.saveAndFlush(c);
        return categorias();
    }

    @Transactional
    public List<CategoriaDTO> actualizarCategoria(int id, CategoriaDTO.Datos d) {
        String[] v = validarCategoria(d, id);
        Categoria c = categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La categoría #" + id + " no existe."));
        c.setNombre(v[0]);
        c.setIcono(v[1]);
        categoriaRepository.flush();
        return categorias();
    }

    @Transactional
    public List<CategoriaDTO> eliminarCategoria(int id) {
        long productos = productoRepository.countByCategoriaIdCategoria(id);
        if (productos > 0) {
            throw new BusinessConflictException("No se puede eliminar: la categoría tiene " + productos
                    + " producto(s). Muévelos a otra categoría primero.");
        }
        if (!categoriaRepository.existsById(id)) throw new ResourceNotFoundException("La categoría #" + id + " no existe.");
        categoriaRepository.deleteById(id);
        categoriaRepository.flush();
        return categorias();
    }

    private String[] validarCategoria(CategoriaDTO.Datos d, int id) {
        if (d == null || !tieneTexto(d.nombre())) throw new InvalidDataException("Escribe el nombre de la categoría.");
        String nombre = d.nombre().trim();
        if (nombre.length() > 60) throw new InvalidDataException("Máximo 60 caracteres.");
        if (categoriaRepository.existsByNombreAndIdCategoriaNot(nombre, id)) throw new BusinessConflictException("Ya existe la categoría " + nombre + ".");
        String icono = tieneTexto(d.icono()) && ICONOS.contains(d.icono().trim()) ? d.icono().trim() : "estrella";
        return new String[]{nombre, icono};
    }
}
