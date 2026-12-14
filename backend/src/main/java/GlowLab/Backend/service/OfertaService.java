package GlowLab.Backend.service;

import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.OfertaDTO;
import GlowLab.Backend.entity.Oferta;
import GlowLab.Backend.repository.OfertaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static GlowLab.Backend.util.TextoUtil.recortar;
import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/** Ofertas que llegan al panel de notificaciones de los clientes. */
@Service
public class OfertaService {

    private final OfertaRepository ofertaRepository;

    public OfertaService(OfertaRepository ofertaRepository) {
        this.ofertaRepository = ofertaRepository;
    }

    private OfertaDTO aDTO(Oferta o) {
        OfertaDTO d = new OfertaDTO();
        d.setIdOferta(o.getIdOferta());
        d.setTitulo(o.getTitulo());
        d.setMensaje(o.getMensaje());
        d.setEnlace(o.getEnlace());
        d.setActiva(o.isActiva());
        d.setFechaCreacion(o.getFechaCreacion());
        return d;
    }

    @Transactional(readOnly = true)
    public List<OfertaDTO> ofertas(boolean soloActivas) {
        return (soloActivas ? ofertaRepository.findByActivaTrueOrderByFechaCreacionDescIdOfertaDesc()
                : ofertaRepository.findAllByOrderByFechaCreacionDescIdOfertaDesc()).stream().map(this::aDTO).toList();
    }

    @Transactional
    public void crearOferta(OfertaDTO.Datos d) {
        validarOferta(d);
        Oferta o = new Oferta();
        llenar(o, d);
        ofertaRepository.save(o);
    }

    @Transactional
    public void actualizarOferta(int id, OfertaDTO.Datos d) {
        validarOferta(d);
        Oferta o = ofertaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La oferta #" + id + " no existe."));
        llenar(o, d);
    }

    @Transactional
    public void eliminarOferta(int id) {
        if (!ofertaRepository.existsById(id)) throw new ResourceNotFoundException("La oferta #" + id + " no existe.");
        ofertaRepository.deleteById(id);
    }

    private void llenar(Oferta o, OfertaDTO.Datos d) {
        o.setTitulo(d.titulo().trim());
        o.setMensaje(d.mensaje().trim());
        o.setEnlace(recortar(d.enlace(), 255));
        o.setActiva(d.activa() == null || d.activa());
    }

    private void validarOferta(OfertaDTO.Datos d) {
        if (!tieneTexto(d.titulo()) || !tieneTexto(d.mensaje())) {
            throw new InvalidDataException("La oferta necesita título y mensaje.");
        }
        if (d.titulo().trim().length() > 100 || d.mensaje().trim().length() > 255) {
            throw new InvalidDataException("Título máx. 100 caracteres y mensaje máx. 255.");
        }
    }
}
