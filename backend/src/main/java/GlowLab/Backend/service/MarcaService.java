package GlowLab.Backend.service;

import GlowLab.Backend.dto.MarcaDTO;
import GlowLab.Backend.entity.Marca;
import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.repository.MarcaRepository;
import GlowLab.Backend.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/** Marcas de los productos: el admin puede crear, renombrar y eliminar (si no tienen productos). */
@Service
public class MarcaService {

    private final MarcaRepository marcaRepository;
    private final ProductoRepository productoRepository;

    public MarcaService(MarcaRepository marcaRepository, ProductoRepository productoRepository) {
        this.marcaRepository = marcaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<String> nombres() {
        return marcaRepository.findAllByOrderByNombreAsc().stream().map(Marca::getNombre).toList();
    }

    /** Marcas con cuántos productos tiene cada una, para el panel del admin. */
    @Transactional(readOnly = true)
    public List<MarcaDTO> marcas() {
        return marcaRepository.listarConTotales();
    }

    /** Busca la marca por nombre; si no existe la crea (lo usa la importación del .txt). */
    @Transactional
    public Marca obtenerOCrear(String nombre) {
        return marcaRepository.findByNombre(nombre).orElseGet(() -> {
            Marca m = new Marca();
            m.setNombre(nombre);
            return marcaRepository.save(m);
        });
    }

    @Transactional
    public List<MarcaDTO> crearMarca(MarcaDTO.Datos d) {
        Marca m = new Marca();
        m.setNombre(validarNombre(d, 0));
        marcaRepository.saveAndFlush(m);
        return marcas();
    }

    /** Renombrar una marca cambia el nombre en todos sus productos (están unidos por id_marca). */
    @Transactional
    public List<MarcaDTO> actualizarMarca(int id, MarcaDTO.Datos d) {
        String nombre = validarNombre(d, id);
        Marca m = marcaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La marca #" + id + " no existe."));
        m.setNombre(nombre);
        marcaRepository.flush();
        return marcas();
    }

    @Transactional
    public List<MarcaDTO> eliminarMarca(int id) {
        if (!marcaRepository.existsById(id)) throw new ResourceNotFoundException("La marca #" + id + " no existe.");
        long productos = productoRepository.countByMarcaIdMarca(id);
        if (productos > 0) {
            throw new BusinessConflictException("No se puede eliminar: la marca tiene " + productos
                    + " producto(s). Cámbialos a otra marca primero.");
        }
        marcaRepository.deleteById(id);
        marcaRepository.flush();
        return marcas();
    }

    private String validarNombre(MarcaDTO.Datos d, int id) {
        if (d == null || !tieneTexto(d.nombre())) throw new InvalidDataException("Escribe el nombre de la marca.");
        String nombre = d.nombre().trim().replaceAll("\\s+", " ");
        if (nombre.length() > 60) throw new InvalidDataException("Máximo 60 caracteres.");
        if (marcaRepository.existsByNombreAndIdMarcaNot(nombre, id)) {
            throw new BusinessConflictException("Ya existe la marca " + nombre + ".");
        }
        return nombre;
    }
}
