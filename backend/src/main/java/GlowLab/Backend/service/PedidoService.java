package GlowLab.Backend.service;

import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.PedidoDTO;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.entity.Pedido;
import GlowLab.Backend.entity.PedidoHistorial;
import GlowLab.Backend.entity.Venta;
import GlowLab.Backend.repository.DetalleVentaRepository;
import GlowLab.Backend.repository.DevolucionItemRepository;
import GlowLab.Backend.repository.PedidoHistorialRepository;
import GlowLab.Backend.repository.PedidoRepository;
import GlowLab.Backend.repository.VarianteProductoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static GlowLab.Backend.util.TextoUtil.recortar;
import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/**
 * Pedidos: forma de pago, entrega y seguimiento.
 * Estados: RECIBIDO -> PREPARANDO -> ENVIADO -> ENTREGADO  |  CANCELADO
 */
@Service
public class PedidoService {

    /** Estados en los que el pedido ya no está activo. */
    public static final Set<String> ESTADOS_CERRADOS = Set.of("ENTREGADO", "CANCELADO");

    private final PedidoRepository pedidoRepository;
    private final PedidoHistorialRepository historialRepository;
    private final DetalleVentaRepository detalleRepository;
    private final DevolucionItemRepository devolucionItemRepository;
    private final VarianteProductoRepository varianteRepository;
    private final ClienteService clienteService;
    private final AlertaStockService alertaService;
    private final CorreoEnviadoService correoService;
    private final PedidoService self;
    private final SecureRandom aleatorio = new SecureRandom();

    @Value("${glowlab.tienda.direccion:GlowLab Studio · Cra. 7 #45-12, Bogotá}")
    private String direccionTienda;

    public PedidoService(PedidoRepository pedidoRepository, PedidoHistorialRepository historialRepository,
                         DetalleVentaRepository detalleRepository, DevolucionItemRepository devolucionItemRepository,
                         VarianteProductoRepository varianteRepository, ClienteService clienteService,
                         AlertaStockService alertaService, CorreoEnviadoService correoService,
                         @Lazy PedidoService self) {
        this.pedidoRepository = pedidoRepository;
        this.historialRepository = historialRepository;
        this.detalleRepository = detalleRepository;
        this.devolucionItemRepository = devolucionItemRepository;
        this.varianteRepository = varianteRepository;
        this.clienteService = clienteService;
        this.alertaService = alertaService;
        this.correoService = correoService;
        this.self = self;
    }

    // =====================================================================
    //  Conversión entidad -> DTO
    // =====================================================================

    /** Datos del pedido con su venta y cliente (sin productos ni historial). */
    private PedidoDTO aDTO(Pedido p) {
        Venta v = p.getVenta();
        Cliente c = v.getCliente();
        PedidoDTO d = new PedidoDTO();
        d.setIdPedido(p.getIdPedido());
        d.setIdVenta(v.getIdVenta());
        d.setCodigoSeguimiento(p.getCodigoSeguimiento());
        d.setCodigoCliente(c.getCodigoUnico());
        d.setNombreCliente(c.getNombre());
        d.setMetodoPago(p.getMetodoPago());
        d.setDetallePago(p.getDetallePago());
        d.setEstadoPago(p.getEstadoPago());
        d.setTipoEntrega(p.getTipoEntrega());
        d.setDireccion(p.getDireccion());
        d.setCiudad(p.getCiudad());
        d.setTelefono(p.getTelefono());
        d.setNotas(p.getNotas());
        d.setNombreContacto(p.getNombreContacto());
        d.setEmailContacto(p.getEmailContacto());
        d.setInvitado(ClienteService.INVITADO.equals(c.getCodigoUnico()));
        d.setEstado(p.getEstado());
        d.setTotal(v.getTotal());
        d.setPuntosGanados(v.getPuntosGanados());
        d.setCantidadArticulos((int) detalleRepository.articulosDeVenta(v.getIdVenta()));
        d.setFechaPedido(v.getFechaVenta());
        d.setFechaActualizacion(p.getFechaActualizacion());
        return d;
    }

    /** Agrega los productos (con lo ya devuelto) y el historial del pedido. */
    private PedidoDTO completo(Pedido p) {
        PedidoDTO d = aDTO(p);
        d.setItems(itemsPedido(p.getVenta().getIdVenta()));
        d.setHistorial(historialRepository.findByPedidoIdPedidoOrderByFechaAscIdHistorialAsc(p.getIdPedido()).stream()
                .map(h -> new PedidoDTO.Historial(h.getEstado(), h.getNota(), h.getFecha()))
                .toList());
        return d;
    }

    /** Líneas de una venta; "devuelto" suma las unidades en devoluciones no rechazadas. */
    @Transactional(readOnly = true)
    public List<PedidoDTO.Item> itemsPedido(int idVenta) {
        Map<Integer, Integer> devuelto = devolucionItemRepository.devueltoPorDetalle(idVenta).stream()
                .collect(Collectors.toMap(f -> (Integer) f[0], f -> ((Number) f[1]).intValue()));
        return detalleRepository.detallesDeVenta(idVenta).stream()
                .map(d -> new PedidoDTO.Item(d.getIdDetalle(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal(),
                        d.getVariante().getTono(), d.getVariante().getCodigoHex(), d.getVariante().getImagenUrl(),
                        d.getVariante().getProducto().getNombre(), devuelto.getOrDefault(d.getIdDetalle(), 0)))
                .toList();
    }

    // =====================================================================
    //  Crear pedido (lo llama VentaService dentro de la transacción de la compra)
    // =====================================================================

    @Transactional
    public Pedido crearPedido(Venta venta, String metodoPago, String detallePago, String estadoPago, String tipoEntrega,
                              String direccion, String ciudad, String telefono, String notas,
                              String nombreContacto, String emailContacto) {
        Pedido p = new Pedido();
        p.setVenta(venta);
        p.setCodigoSeguimiento(generarCodigoSeguimiento());
        p.setMetodoPago(metodoPago);
        p.setDetallePago(detallePago);
        p.setEstadoPago(estadoPago);
        p.setTipoEntrega(tipoEntrega);
        p.setDireccion(direccion);
        p.setCiudad(ciudad);
        p.setTelefono(telefono);
        p.setNotas(notas);
        p.setNombreContacto(nombreContacto);
        p.setEmailContacto(emailContacto);
        p.setEstado("RECIBIDO");
        return pedidoRepository.save(p);
    }

    @Transactional
    public void agregarHistorial(Pedido pedido, String estado, String nota) {
        PedidoHistorial h = new PedidoHistorial();
        h.setPedido(pedido);
        h.setEstado(estado);
        h.setNota(nota);
        historialRepository.save(h);
    }

    /** Código de seguimiento legible y único: GLW-XXXXXX (sin letras confusas como O/0, I/1). */
    private String generarCodigoSeguimiento() {
        String letras = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        String codigo;
        do {
            StringBuilder sb = new StringBuilder("GLW-");
            for (int i = 0; i < 6; i++) sb.append(letras.charAt(aleatorio.nextInt(letras.length())));
            codigo = sb.toString();
        } while (pedidoRepository.existsByCodigoSeguimiento(codigo));
        return codigo;
    }

    // =====================================================================
    //  Consultas
    // =====================================================================

    @Transactional(readOnly = true)
    public Optional<Pedido> entidadPorId(int idPedido) {
        return pedidoRepository.buscarPorId(idPedido);
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> entidadPorVenta(int idVenta) {
        return pedidoRepository.buscarPorVenta(idVenta);
    }

    @Transactional(readOnly = true)
    public Optional<PedidoDTO> pedidoPorVenta(int idVenta) {
        return pedidoRepository.buscarPorVenta(idVenta).map(this::completo);
    }

    @Transactional(readOnly = true)
    public Optional<LocalDateTime> fechaEntrega(int idPedido) {
        return Optional.ofNullable(historialRepository.fechaEntrega(idPedido));
    }

    /** Consulta pública por código de seguimiento (oculta parte de la dirección y el teléfono). */
    @Transactional(readOnly = true)
    public PedidoDTO pedidoPorSeguimiento(String codigo) {
        if (!tieneTexto(codigo)) throw new InvalidDataException("Escribe tu código de seguimiento (ej. GLW-7K2Q9M).");
        String c = codigo.trim().toUpperCase();
        PedidoDTO p = pedidoRepository.buscarPorCodigo(c).map(this::completo)
                .orElseThrow(() -> new ResourceNotFoundException("No encontramos el pedido " + c + "."));
        if (p.getDireccion() != null) {
            String d = p.getDireccion();
            p.setDireccion(d.length() > 6 ? d.substring(0, 6) + "••••" : "••••");
        }
        if (p.getTelefono() != null && p.getTelefono().length() > 4) {
            p.setTelefono("•••• " + p.getTelefono().substring(p.getTelefono().length() - 4));
        }
        p.setCodigoCliente(null);
        p.setEmailContacto(null);
        return p;
    }

    @Transactional(readOnly = true)
    public List<PedidoDTO> pedidosDeCliente(int idCliente) {
        return pedidoRepository.listarDeCliente(idCliente).stream().map(this::completo).toList();
    }

    @Transactional(readOnly = true)
    public boolean codigoCorrespondeAVenta(int idVenta, String codigo) {
        return codigo != null && pedidoRepository.buscarPorVenta(idVenta)
                .map(p -> p.getCodigoSeguimiento().equalsIgnoreCase(codigo.trim())).orElse(false);
    }

    /** estado: un estado concreto, "activos" o "todos". */
    @Transactional(readOnly = true)
    public List<PedidoDTO> pedidosAdmin(String estado) {
        List<Pedido> lista = switch (estado == null ? "todos" : estado) {
            case "todos" -> pedidoRepository.listarTodos();
            case "activos" -> pedidoRepository.listarExcepto(ESTADOS_CERRADOS);
            default -> pedidoRepository.listarPorEstado(estado);
        };
        return lista.stream().map(this::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public PedidoDTO pedidoAdmin(int idPedido) {
        return pedidoRepository.buscarPorId(idPedido).map(this::completo)
                .orElseThrow(() -> new ResourceNotFoundException("El pedido #" + idPedido + " no existe."));
    }

    // =====================================================================
    //  Cambiar estado (admin)
    // =====================================================================

    /**
     * Avanza el estado del pedido. Flujo permitido:
     * RECIBIDO -> PREPARANDO -> ENVIADO -> ENTREGADO, y CANCELADO desde RECIBIDO o PREPARANDO.
     * Al cancelar se devuelve el stock, se descuentan los puntos ganados y se reembolsa el pago aprobado.
     * El cambio se guarda en una transacción protegida con el mismo candado de las compras.
     */
    public PedidoDTO cambiarEstadoPedido(int idPedido, PedidoDTO.EstadoDatos d) {
        PedidoDTO p = pedidoAdmin(idPedido);
        String nuevo = d == null || d.estado() == null ? "" : d.estado().trim().toUpperCase();
        Map<String, Set<String>> permitidos = Map.of(
                "RECIBIDO", Set.of("PREPARANDO", "CANCELADO"),
                "PREPARANDO", Set.of("ENVIADO", "CANCELADO"),
                "ENVIADO", Set.of("ENTREGADO"));
        if (!permitidos.getOrDefault(p.getEstado(), Set.of()).contains(nuevo)) {
            throw new BusinessConflictException("No se puede pasar de " + p.getEstado() + " a " + nuevo + ".");
        }
        boolean recoger = "RECOGER".equals(p.getTipoEntrega());
        String notaBase = switch (nuevo) {
            case "PREPARANDO" -> "Estamos alistando tus productos con mucho cariño";
            case "ENVIADO" -> recoger ? "¡Tu pedido está listo para recoger en " + direccionTienda + "!" : "Tu pedido va en camino";
            case "ENTREGADO" -> "Pedido entregado. ¡Gracias por brillar con GlowLab!";
            default -> "Pedido cancelado";
        };
        String nota = tieneTexto(d.nota()) ? notaBase + " · " + recortar(d.nota(), 150) : notaBase;
        String estadoPago = p.getEstadoPago();
        if (nuevo.equals("ENTREGADO") && "PENDIENTE".equals(estadoPago)) estadoPago = "APROBADO";
        if (nuevo.equals("CANCELADO") && "APROBADO".equals(estadoPago)) estadoPago = "REEMBOLSADO";

        synchronized (VarianteProductoService.CANDADO_STOCK) {
            self.guardarCambioEstado(idPedido, nuevo, estadoPago, nota);
        }

        String emailPedido = p.getEmailContacto();
        if (emailPedido != null) {
            Integer idCli = p.isInvitado() ? null : clienteService.buscarPorCodigo(p.getCodigoCliente()).getIdCliente();
            correoService.enviarAsync(idCli, null, "SEGUIMIENTO", emailPedido, "Tu pedido " + p.getCodigoSeguimiento() + ": " + nuevo.toLowerCase() + " · GlowLab",
                    "Hola" + (p.getNombreContacto() != null ? " " + p.getNombreContacto().split(" ")[0] : "") + ",\n\n" + nota
                            + "\n\nCódigo de seguimiento: " + p.getCodigoSeguimiento() + "\n🌻 GlowLab");
        }
        if (nuevo.equals("CANCELADO")) {
            // Si el stock volvió a superar el mínimo, se atienden las alertas de esas variantes
            detalleRepository.variantesDeVenta(p.getIdVenta()).forEach(alertaService::revisarAlertaManual);
        }
        return pedidoAdmin(idPedido);
    }

    /** Parte transaccional del cambio de estado: commit si todo sale bien, rollback si algo falla. */
    @Transactional
    public void guardarCambioEstado(int idPedido, String nuevo, String estadoPago, String nota) {
        Pedido pedido = pedidoRepository.buscarPorId(idPedido).orElseThrow();
        pedido.setEstado(nuevo);
        pedido.setEstadoPago(estadoPago);
        agregarHistorial(pedido, nuevo, nota);
        if (nuevo.equals("CANCELADO")) {
            Venta venta = pedido.getVenta();
            Cliente cliente = venta.getCliente();
            int puntos = venta.getPuntosGanados();
            varianteRepository.restaurarStockVenta(venta.getIdVenta());
            if (!ClienteService.INVITADO.equals(cliente.getCodigoUnico())) {
                clienteService.restarPuntos(cliente.getIdCliente(), puntos);
            }
        }
    }
}
