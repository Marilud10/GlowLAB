package GlowLab.Backend.service;

import GlowLab.Backend.dto.CorreoDTO;
import GlowLab.Backend.entity.CorreoEnviado;
import GlowLab.Backend.repository.ClienteRepository;
import GlowLab.Backend.repository.CorreoEnviadoRepository;
import GlowLab.Backend.repository.VarianteProductoRepository;
import GlowLab.Backend.util.CorreoUtil;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Envío y registro de correos (tabla correos_enviados). */
@Service
public class CorreoEnviadoService {

    private final CorreoEnviadoRepository correoRepository;
    private final ClienteRepository clienteRepository;
    private final VarianteProductoRepository varianteRepository;
    private final CorreoUtil correo;

    public CorreoEnviadoService(CorreoEnviadoRepository correoRepository, ClienteRepository clienteRepository,
                                VarianteProductoRepository varianteRepository, CorreoUtil correo) {
        this.correoRepository = correoRepository;
        this.clienteRepository = clienteRepository;
        this.varianteRepository = varianteRepository;
        this.correo = correo;
    }

    /**
     * Envía un correo en segundo plano y lo registra en correos_enviados.
     * Si se llama dentro de una transacción, espera a que se confirme (commit) para no enviar
     * correos de operaciones que terminaron en rollback.
     */
    public void enviarAsync(Integer idCliente, Integer idVariante, String tipo, String destinatario, String asunto, String cuerpo) {
        if (!CorreoUtil.esCorreoValido(destinatario)) return;
        Runnable envio = () -> correo.enviarAsync(destinatario, asunto, cuerpo).thenAccept(estado -> {
            try {
                registrar(idCliente, idVariante, tipo, destinatario, asunto, cuerpo, estado);
            } catch (Exception e) {
                System.err.println("[Correo] No se pudo registrar: " + e.getMessage());
            }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    // En otro hilo: así el registro abre su propia transacción (no la que ya se confirmó)
                    CompletableFuture.runAsync(envio);
                }
            });
        } else {
            envio.run();
        }
    }

    /** Envía de inmediato (se usa desde tareas que ya corren en segundo plano) y devuelve ENVIADO o SIMULADO. */
    public String enviarAhora(String destinatario, String asunto, String cuerpo) {
        return correo.enviar(destinatario, asunto, cuerpo);
    }

    @Transactional
    public void registrar(Integer idCliente, Integer idVariante, String tipo, String destinatario,
                          String asunto, String cuerpo, String estado) {
        CorreoEnviado c = new CorreoEnviado();
        c.setCliente(idCliente == null ? null : clienteRepository.getReferenceById(idCliente));
        c.setVariante(idVariante == null ? null : varianteRepository.getReferenceById(idVariante));
        c.setTipo(tipo);
        c.setDestinatario(destinatario);
        c.setAsunto(asunto.length() > 200 ? asunto.substring(0, 200) : asunto);
        c.setCuerpo(cuerpo.length() > 2000 ? cuerpo.substring(0, 2000) : cuerpo);
        c.setEstado(estado);
        correoRepository.save(c);
    }

    @Transactional(readOnly = true)
    public boolean avisoReciente(int idCliente, int idVariante) {
        return correoRepository.avisoReciente(idCliente, idVariante) > 0;
    }

    @Transactional(readOnly = true)
    public List<CorreoDTO.DeCliente> correosDeCliente(int idCliente) {
        return correoRepository.findByClienteIdClienteOrderByFechaDescIdCorreoDesc(idCliente, PageRequest.of(0, 20)).stream()
                .map(c -> new CorreoDTO.DeCliente(c.getIdCorreo(), c.getTipo(), c.getAsunto(), c.getCuerpo(), c.getEstado(), c.getFecha()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CorreoDTO.ParaAdmin> correosRecientes() {
        return correoRepository.recientes(PageRequest.of(0, 40)).stream()
                .map(c -> new CorreoDTO.ParaAdmin(c.getIdCorreo(), c.getTipo(), c.getDestinatario(), c.getAsunto(), c.getEstado(),
                        c.getFecha(), c.getCliente() == null ? null : c.getCliente().getNombre()))
                .toList();
    }
}
