package GlowLab.Backend.service;

import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.exception.BusinessRuleException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.DevolucionDTO;
import GlowLab.Backend.dto.PedidoDTO;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.entity.DetalleVenta;
import GlowLab.Backend.entity.Devolucion;
import GlowLab.Backend.entity.DevolucionItem;
import GlowLab.Backend.entity.Pedido;
import GlowLab.Backend.repository.DetalleVentaRepository;
import GlowLab.Backend.repository.DevolucionItemRepository;
import GlowLab.Backend.repository.DevolucionRepository;
import GlowLab.Backend.repository.VarianteProductoRepository;
import GlowLab.Backend.util.ArchivoTxtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static GlowLab.Backend.util.TextoUtil.recortar;
import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/**
 * Devoluciones (solo cuentas registradas y pedidos entregados).
 * SOLICITADA -> APROBADA -> REEMBOLSADA  |  RECHAZADA
 */
@Service
public class DevolucionService {

    public static final List<String> MOTIVOS_DEVOLUCION = List.of("Producto defectuoso", "Llegó dañado",
            "El tono no es el que esperaba", "Reacción en la piel", "Recibí un producto equivocado", "Otro motivo");

    private final DevolucionRepository devolucionRepository;
    private final DevolucionItemRepository itemRepository;
    private final DetalleVentaRepository detalleRepository;
    private final VarianteProductoRepository varianteRepository;
    private final PedidoService pedidoService;
    private final ClienteService clienteService;
    private final AlertaStockService alertaService;
    private final CorreoEnviadoService correoService;
    private final DevolucionService self;
    private final int pesosPorPunto;

    @Value("${glowlab.devoluciones.dias:30}")
    private int diasDevolucion;

    public DevolucionService(DevolucionRepository devolucionRepository, DevolucionItemRepository itemRepository,
                             DetalleVentaRepository detalleRepository, VarianteProductoRepository varianteRepository,
                             PedidoService pedidoService, ClienteService clienteService, AlertaStockService alertaService,
                             CorreoEnviadoService correoService, @Lazy DevolucionService self,
                             @Value("${glowlab.puntos.pesos-por-punto:1000}") int pesosPorPunto) {
        this.devolucionRepository = devolucionRepository;
        this.itemRepository = itemRepository;
        this.detalleRepository = detalleRepository;
        this.varianteRepository = varianteRepository;
        this.pedidoService = pedidoService;
        this.clienteService = clienteService;
        this.alertaService = alertaService;
        this.correoService = correoService;
        this.self = self;
        this.pesosPorPunto = pesosPorPunto;
    }

    public Map<String, Object> opcionesDevolucion() {
        return Map.of("motivos", MOTIVOS_DEVOLUCION, "dias", diasDevolucion, "tiposSugerencia", SugerenciaService.TIPOS_SUGERENCIA);
    }

    // =====================================================================
    //  Conversión entidad -> DTO
    // =====================================================================

    private List<DevolucionDTO.Item> items(int idDevolucion) {
        return itemRepository.itemsDeDevolucion(idDevolucion).stream()
                .map(i -> {
                    DetalleVenta d = i.getDetalle();
                    return new DevolucionDTO.Item(d.getIdDetalle(), i.getCantidad(), d.getPrecioUnitario(),
                            d.getVariante().getIdVariante(), d.getVariante().getTono(), d.getVariante().getCodigoHex(),
                            d.getVariante().getImagenUrl(), d.getVariante().getProducto().getNombre());
                })
                .toList();
    }

    private DevolucionDTO aDTO(Devolucion dv) {
        DevolucionDTO d = new DevolucionDTO();
        d.setIdDevolucion(dv.getIdDevolucion());
        d.setIdPedido(dv.getPedido().getIdPedido());
        d.setCodigoSeguimiento(dv.getPedido().getCodigoSeguimiento());
        d.setIdCliente(dv.getCliente().getIdCliente());
        d.setNombreCliente(dv.getCliente().getNombre());
        d.setCodigoCliente(dv.getCliente().getCodigoUnico());
        d.setMotivo(dv.getMotivo());
        d.setComentario(dv.getComentario());
        d.setEstado(dv.getEstado());
        d.setRespuesta(dv.getRespuesta());
        d.setReingresado(dv.isReingresado());
        d.setMonto(dv.getMonto());
        d.setFechaSolicitud(dv.getFechaSolicitud());
        d.setFechaRespuesta(dv.getFechaRespuesta());
        d.setItems(items(dv.getIdDevolucion()));
        return d;
    }

    @Transactional(readOnly = true)
    public List<DevolucionDTO> devolucionesDeCliente(int idCliente) {
        return devolucionRepository.listarDeCliente(idCliente).stream().map(this::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<DevolucionDTO> devolucionesAdmin(String estado) {
        boolean todas = estado == null || estado.isBlank() || estado.equals("todas");
        return (todas ? devolucionRepository.listarTodas() : devolucionRepository.listarPorEstado(estado))
                .stream().map(this::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public DevolucionDTO devolucion(int idDevolucion) {
        return devolucionRepository.buscar(idDevolucion).map(this::aDTO).orElseThrow();
    }

    // =====================================================================
    //  Solicitud del cliente
    // =====================================================================

    /**
     * La clienta pide devolver productos de un pedido ENTREGADO dentro del plazo.
     * Se valida que cada cantidad no supere lo comprado menos lo ya devuelto. Todo en una transacción.
     */
    @Transactional
    public DevolucionDTO solicitarDevolucion(int idCliente, DevolucionDTO.Solicitud s) {
        Cliente cliente = clienteService.entidad(idCliente);
        if (s == null || s.items() == null || s.items().stream().noneMatch(i -> i.cantidad() > 0)) {
            throw new InvalidDataException("Elige al menos un producto y la cantidad a devolver.");
        }
        if (!tieneTexto(s.motivo()) || !MOTIVOS_DEVOLUCION.contains(s.motivo())) {
            throw new InvalidDataException("Elige el motivo de la devolución.");
        }
        Pedido p = pedidoService.entidadPorId(s.idPedido())
                .filter(x -> cliente.getCodigoUnico().equals(x.getVenta().getCliente().getCodigoUnico()))
                .orElseThrow(() -> new ResourceNotFoundException("No encontramos ese pedido en tu cuenta."));
        if (!"ENTREGADO".equals(p.getEstado())) {
            throw new BusinessConflictException("Solo puedes devolver productos de pedidos ya entregados.");
        }
        LocalDateTime entrega = pedidoService.fechaEntrega(p.getIdPedido()).orElse(p.getFechaActualizacion());
        if (entrega != null && entrega.plusDays(diasDevolucion).isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("El plazo de " + diasDevolucion + " días para devoluciones de este pedido ya terminó.");
        }
        Map<Integer, PedidoDTO.Item> detalles = pedidoService.itemsPedido(p.getVenta().getIdVenta()).stream()
                .collect(Collectors.toMap(PedidoDTO.Item::idDetalle, Function.identity()));
        BigDecimal monto = BigDecimal.ZERO;
        for (DevolucionDTO.ItemSolicitud it : s.items()) {
            if (it.cantidad() <= 0) continue;
            PedidoDTO.Item det = detalles.get(it.idDetalle());
            if (det == null) throw new BusinessRuleException("Ese producto no pertenece al pedido.");
            int disponible = det.cantidad() - det.devuelto();
            if (it.cantidad() > disponible) {
                throw new BusinessRuleException("Solo puedes devolver " + disponible + " unidad(es) de " + det.producto() + ".");
            }
            monto = monto.add(det.precioUnitario().multiply(BigDecimal.valueOf(it.cantidad())));
        }
        // Se reembolsa lo realmente pagado: se aplica la misma proporción de descuento (nivel) que tuvo el pedido
        BigDecimal sumaLineas = detalles.values().stream().map(PedidoDTO.Item::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPedido = p.getVenta().getTotal();
        if (sumaLineas.signum() > 0 && totalPedido != null) {
            monto = monto.multiply(totalPedido).divide(sumaLineas, 2, RoundingMode.HALF_UP);
        }

        Devolucion d = new Devolucion();
        d.setPedido(p);
        d.setCliente(cliente);
        d.setMotivo(s.motivo());
        d.setComentario(recortar(s.comentario(), 500));
        d.setEstado("SOLICITADA");
        d.setMonto(monto.setScale(2, RoundingMode.HALF_UP));
        d = devolucionRepository.save(d);
        for (DevolucionDTO.ItemSolicitud i : s.items()) {
            if (i.cantidad() <= 0) continue;
            DevolucionItem item = new DevolucionItem();
            item.setDevolucion(d);
            item.setDetalle(detalleRepository.getReferenceById(i.idDetalle()));
            item.setCantidad(i.cantidad());
            itemRepository.save(item);
        }
        pedidoService.agregarHistorial(p, "ENTREGADO", "Devolución #" + d.getIdDevolucion() + " solicitada (" + s.motivo().toLowerCase() + ")");
        devolucionRepository.flush();
        return aDTO(devolucionRepository.buscar(d.getIdDevolucion()).orElseThrow());
    }

    // =====================================================================
    //  Respuesta del administrador
    // =====================================================================

    /**
     * El admin gestiona la devolución:
     *  APROBAR (opcional: reingresar unidades al inventario) -> REEMBOLSAR, o RECHAZAR con respuesta.
     * Al reembolsar se descuentan los puntos que dieron esos productos.
     */
    public DevolucionDTO responderDevolucion(int idDevolucion, DevolucionDTO.Respuesta r) {
        DevolucionDTO d = devolucionRepository.findById(idDevolucion).map(x -> devolucion(idDevolucion))
                .orElseThrow(() -> new ResourceNotFoundException("La devolución #" + idDevolucion + " no existe."));
        String accion = r == null || r.accion() == null ? "" : r.accion().trim().toUpperCase();
        String respuesta = recortar(r == null ? null : r.respuesta(), 500);
        String nuevoEstado;
        switch (accion) {
            case "APROBAR" -> {
                if (!"SOLICITADA".equals(d.getEstado())) throw new BusinessConflictException("Solo se aprueban devoluciones solicitadas.");
                nuevoEstado = "APROBADA";
            }
            case "RECHAZAR" -> {
                if (!"SOLICITADA".equals(d.getEstado())) throw new BusinessConflictException("Solo se rechazan devoluciones solicitadas.");
                if (respuesta == null) throw new InvalidDataException("Escribe el motivo del rechazo para la clienta.");
                nuevoEstado = "RECHAZADA";
            }
            case "REEMBOLSAR" -> {
                if (!"APROBADA".equals(d.getEstado())) throw new BusinessConflictException("Primero aprueba la devolución.");
                nuevoEstado = "REEMBOLSADA";
            }
            default -> throw new InvalidDataException("Acción no válida.");
        }
        boolean reingresar = "APROBAR".equals(accion) && Boolean.TRUE.equals(r.reingresar());
        String respuestaFinal = respuesta != null ? respuesta : d.getRespuesta();
        synchronized (VarianteProductoService.CANDADO_STOCK) {
            self.guardarRespuesta(idDevolucion, nuevoEstado, respuestaFinal, d.isReingresado() || reingresar, reingresar);
        }
        if (reingresar) {
            d.getItems().forEach(it -> alertaService.revisarAlertaManual(it.idVariante()));
        }
        clienteService.buscarEntidad(d.getIdCliente()).ifPresent(c -> correoService.enviarAsync(c.getIdCliente(), null, "DEVOLUCION", c.getEmail(),
                "Tu devolución #" + idDevolucion + " fue " + nuevoEstado.toLowerCase() + " · GlowLab",
                "Hola " + c.getNombre().split(" ")[0] + ",\n\nTu devolución del pedido " + d.getCodigoSeguimiento() + " ahora está: "
                        + nuevoEstado + ".\n" + (respuestaFinal != null ? "\nMensaje de GlowLab: " + respuestaFinal + "\n" : "")
                        + ("REEMBOLSADA".equals(nuevoEstado) ? "\nValor reembolsado: " + ArchivoTxtUtil.moneda(d.getMonto()) + "\n" : "")
                        + "\n🌻 GlowLab"));
        return devolucion(idDevolucion);
    }

    /** Parte transaccional de la respuesta: estado, stock, puntos e historial juntos (commit o rollback). */
    @Transactional
    public void guardarRespuesta(int idDevolucion, String nuevoEstado, String respuesta, boolean reingresado, boolean reingresarAhora) {
        Devolucion d = devolucionRepository.buscar(idDevolucion).orElseThrow();
        Pedido pedido = d.getPedido();
        int idCliente = d.getCliente().getIdCliente();
        BigDecimal monto = d.getMonto();
        d.setEstado(nuevoEstado);
        d.setRespuesta(respuesta);
        d.setReingresado(reingresado);
        d.setFechaRespuesta(LocalDateTime.now());
        pedidoService.agregarHistorial(pedido, "ENTREGADO", "Devolución #" + idDevolucion + ": "
                + nuevoEstado.toLowerCase() + ("REEMBOLSADA".equals(nuevoEstado) ? " por " + ArchivoTxtUtil.moneda(monto) : ""));
        if (reingresarAhora) varianteRepository.reingresarStockDevolucion(idDevolucion);
        if ("REEMBOLSADA".equals(nuevoEstado)) {
            int puntos = monto.divide(BigDecimal.valueOf(pesosPorPunto), 0, RoundingMode.DOWN).intValue();
            clienteService.restarPuntos(idCliente, puntos);
        }
    }
}
