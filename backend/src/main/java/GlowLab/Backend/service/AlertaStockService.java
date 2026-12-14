package GlowLab.Backend.service;

import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.AlertaStockDTO;
import GlowLab.Backend.entity.AlertaStock;
import GlowLab.Backend.entity.VarianteProducto;
import GlowLab.Backend.repository.AlertaStockRepository;
import GlowLab.Backend.repository.VarianteProductoRepository;
import GlowLab.Backend.util.ArchivoTxtUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Alertas de stock bajo (las crea el trigger al vender y este servicio en cambios manuales). */
@Service
public class AlertaStockService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AlertaStockRepository alertaRepository;
    private final VarianteProductoRepository varianteRepository;
    private final ArchivoTxtUtil archivoTxt;

    public AlertaStockService(AlertaStockRepository alertaRepository, VarianteProductoRepository varianteRepository,
                              ArchivoTxtUtil archivoTxt) {
        this.alertaRepository = alertaRepository;
        this.varianteRepository = varianteRepository;
        this.archivoTxt = archivoTxt;
    }

    private AlertaStockDTO aDTO(AlertaStock a) {
        VarianteProducto v = a.getVariante();
        AlertaStockDTO d = new AlertaStockDTO();
        d.setIdAlerta(a.getIdAlerta());
        d.setIdVariante(v.getIdVariante());
        d.setCodigoSku(v.getCodigoSku());
        d.setProducto(v.getProducto().getNombre());
        d.setTono(v.getTono());
        d.setStockActual(v.getStockActual());
        d.setStockMinimo(v.getStockMinimo());
        d.setMensaje(a.getMensaje());
        d.setFechaAlerta(a.getFechaAlerta());
        d.setAtendida(a.isAtendida());
        return d;
    }

    /** estado: "pendientes", "atendidas" o "todas". */
    @Transactional(readOnly = true)
    public List<AlertaStockDTO> alertas(String estado) {
        List<AlertaStock> lista = switch (estado == null ? "todas" : estado) {
            case "pendientes" -> alertaRepository.listarPorEstado(false);
            case "atendidas" -> alertaRepository.listarPorEstado(true);
            default -> alertaRepository.listarTodas();
        };
        return lista.stream().map(this::aDTO).toList();
    }

    @Transactional
    public void atenderAlerta(int idAlerta) {
        AlertaStock a = alertaRepository.findById(idAlerta)
                .orElseThrow(() -> new ResourceNotFoundException("La alerta #" + idAlerta + " no existe."));
        a.setAtendida(true);
    }

    private static String mensaje(VarianteProducto v) {
        return "Alerta stock bajo en " + v.getCodigoSku() + " (" + v.getTono() + "): quedan " + v.getStockActual() + " unidades";
    }

    private void crearSiNoHayPendiente(VarianteProducto v) {
        if (!alertaRepository.existsByVarianteIdVarianteAndAtendidaFalse(v.getIdVariante())) {
            AlertaStock a = new AlertaStock();
            a.setVariante(v);
            a.setMensaje(mensaje(v));
            a.setAtendida(false);
            alertaRepository.save(a);
        }
    }

    /** Tras un cambio manual de stock: crea alerta si quedó bajo, o atiende las pendientes si se repuso. */
    @Transactional
    public void revisarAlertaManual(int idVariante) {
        varianteRepository.findById(idVariante).ifPresent(v -> {
            if (v.getStockActual() <= v.getStockMinimo()) {
                crearSiNoHayPendiente(v);
            } else {
                alertaRepository.atenderDeVariante(idVariante);
            }
        });
    }

    @Transactional
    public void atenderDeVariante(int idVariante) {
        alertaRepository.atenderDeVariante(idVariante);
    }

    /**
     * Después de una venta: si el tono quedó con stock bajo se asegura de que exista la alerta
     * (normalmente ya la creó el trigger trg_after_insert_detalle_venta) y la registra en alertas_log.txt.
     */
    @Transactional
    public void revisarDespuesDeVenta(int idVariante) {
        varianteRepository.findById(idVariante)
                .filter(v -> v.getStockActual() <= v.getStockMinimo())
                .ifPresent(v -> {
                    crearSiNoHayPendiente(v);
                    archivoTxt.agregarLinea("alertas_log.txt",
                            LocalDateTime.now().format(FORMATO) + " | " + mensaje(v) + " | mínimo: " + v.getStockMinimo());
                    System.out.println("[AlertaStock] " + mensaje(v));
                });
    }
}
