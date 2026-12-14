package GlowLab.Backend.service;

import GlowLab.Backend.entity.Marca;
import GlowLab.Backend.repository.MarcaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Marcas de los productos. */
@Service
public class MarcaService {

    private final MarcaRepository marcaRepository;

    public MarcaService(MarcaRepository marcaRepository) {
        this.marcaRepository = marcaRepository;
    }

    @Transactional(readOnly = true)
    public List<String> nombres() {
        return marcaRepository.findAllByOrderByNombreAsc().stream().map(Marca::getNombre).toList();
    }

    /** Busca la marca por nombre; si no existe la crea. */
    @Transactional
    public Marca obtenerOCrear(String nombre) {
        return marcaRepository.findByNombre(nombre).orElseGet(() -> {
            Marca m = new Marca();
            m.setNombre(nombre);
            return marcaRepository.save(m);
        });
    }
}
