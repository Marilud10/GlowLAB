package GlowLab.Backend.service;

import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.SugerenciaDTO;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.entity.Sugerencia;
import GlowLab.Backend.repository.SugerenciaRepository;
import GlowLab.Backend.util.CorreoUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static GlowLab.Backend.util.TextoUtil.recortar;
import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/** Buzón de sugerencias: cualquier persona puede escribir; con cuenta queda en su perfil. */
@Service
public class SugerenciaService {

    public static final List<String> TIPOS_SUGERENCIA = List.of("SUGERENCIA", "FELICITACION", "QUEJA", "IDEA_PRODUCTO");

    private final SugerenciaRepository sugerenciaRepository;
    private final ClienteService clienteService;
    private final CorreoEnviadoService correoService;

    public SugerenciaService(SugerenciaRepository sugerenciaRepository, ClienteService clienteService,
                             CorreoEnviadoService correoService) {
        this.sugerenciaRepository = sugerenciaRepository;
        this.clienteService = clienteService;
        this.correoService = correoService;
    }

    private SugerenciaDTO aDTO(Sugerencia s) {
        SugerenciaDTO d = new SugerenciaDTO();
        d.setIdSugerencia(s.getIdSugerencia());
        d.setIdCliente(s.getCliente() == null ? null : s.getCliente().getIdCliente());
        d.setNombre(s.getNombre());
        d.setEmail(s.getEmail());
        d.setTipo(s.getTipo());
        d.setMensaje(s.getMensaje());
        d.setCalificacion(s.getCalificacion());
        d.setEstado(s.getEstado());
        d.setRespuesta(s.getRespuesta());
        d.setFecha(s.getFecha());
        d.setFechaRespuesta(s.getFechaRespuesta());
        return d;
    }

    @Transactional
    public void enviarSugerencia(Integer idCliente, SugerenciaDTO.Datos d) {
        if (d == null || !tieneTexto(d.mensaje())) throw new InvalidDataException("Escribe tu mensaje.");
        String tipo = tieneTexto(d.tipo()) ? d.tipo().trim().toUpperCase() : "SUGERENCIA";
        if (!TIPOS_SUGERENCIA.contains(tipo)) throw new InvalidDataException("Tipo de mensaje no válido.");
        if (d.mensaje().trim().length() > 1000) throw new InvalidDataException("El mensaje puede tener máximo 1000 caracteres.");
        Integer calificacion = d.calificacion();
        if (calificacion != null && (calificacion < 1 || calificacion > 5)) calificacion = null;
        Sugerencia s = new Sugerencia();
        if (idCliente != null) {
            Cliente c = clienteService.entidad(idCliente);
            s.setCliente(c);
            s.setNombre(c.getNombre());
            s.setEmail(c.getEmail());
        } else {
            String email = tieneTexto(d.email()) ? d.email().trim().toLowerCase() : null;
            if (email != null && !CorreoUtil.esCorreoValido(email)) throw new InvalidDataException("El correo no es válido.");
            s.setNombre(recortar(d.nombre(), 100));
            s.setEmail(email);
        }
        s.setTipo(tipo);
        s.setMensaje(d.mensaje().trim());
        s.setCalificacion(calificacion);
        s.setEstado("NUEVA");
        sugerenciaRepository.save(s);
    }

    @Transactional(readOnly = true)
    public List<SugerenciaDTO> sugerenciasDeCliente(int idCliente) {
        return sugerenciaRepository.findByClienteIdClienteOrderByFechaDesc(idCliente).stream().map(this::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<SugerenciaDTO> sugerenciasAdmin(String estado) {
        boolean todas = estado == null || estado.isBlank() || estado.equals("todas");
        return (todas ? sugerenciaRepository.findAllByOrderByFechaDescIdSugerenciaDesc()
                : sugerenciaRepository.findByEstadoOrderByFechaDescIdSugerenciaDesc(estado))
                .stream().map(this::aDTO).toList();
    }

    @Transactional
    public SugerenciaDTO responderSugerencia(int id, SugerenciaDTO.Respuesta r) {
        Sugerencia s = sugerenciaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El mensaje #" + id + " no existe."));
        String estado = r == null || r.estado() == null ? "" : r.estado().trim().toUpperCase();
        if (!Set.of("EN_REVISION", "RESPONDIDA", "ARCHIVADA", "NUEVA").contains(estado)) throw new InvalidDataException("Estado no válido.");
        String respuesta = recortar(r.respuesta(), 1000);
        if ("RESPONDIDA".equals(estado) && respuesta == null) throw new InvalidDataException("Escribe la respuesta.");
        String respuestaFinal = respuesta != null ? respuesta : s.getRespuesta();
        s.setEstado(estado);
        s.setRespuesta(respuestaFinal);
        if (respuestaFinal != null) s.setFechaRespuesta(LocalDateTime.now());
        if ("RESPONDIDA".equals(estado) && s.getEmail() != null) {
            correoService.enviarAsync(s.getCliente() == null ? null : s.getCliente().getIdCliente(), null, "BUZON", s.getEmail(),
                    "Respuesta a tu mensaje · GlowLab",
                    "Hola" + (s.getNombre() != null ? " " + s.getNombre().split(" ")[0] : "") + ",\n\nGracias por escribirnos. Esta es nuestra respuesta:\n\n"
                            + respuesta + "\n\nTu mensaje: \"" + s.getMensaje() + "\"\n\n🌻 GlowLab");
        }
        return aDTO(s);
    }
}
