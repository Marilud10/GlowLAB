package GlowLab.Backend.service;

import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.exception.BusinessRuleException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.AlertaStockDTO;
import GlowLab.Backend.dto.ClienteDTO;
import GlowLab.Backend.dto.VarianteProductoDTO;
import GlowLab.Backend.dto.VentaDTO;
import GlowLab.Backend.dto.PedidoDTO;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.entity.DetalleVenta;
import GlowLab.Backend.entity.Pedido;
import GlowLab.Backend.entity.Venta;
import GlowLab.Backend.observer.CompraEvento;
import GlowLab.Backend.observer.CompraObserver;
import GlowLab.Backend.repository.ClienteRepository;
import GlowLab.Backend.repository.DetalleVentaRepository;
import GlowLab.Backend.repository.VarianteProductoRepository;
import GlowLab.Backend.repository.VentaRepository;
import GlowLab.Backend.util.ArchivoTxtUtil;
import GlowLab.Backend.util.CorreoUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import static GlowLab.Backend.util.ArchivoTxtUtil.col;
import static GlowLab.Backend.util.ArchivoTxtUtil.linea;
import static GlowLab.Backend.util.ArchivoTxtUtil.moneda;
import static GlowLab.Backend.util.TextoUtil.recortar;
import static GlowLab.Backend.util.TextoUtil.soloDigitos;
import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/**
 * Ventas: carrito, compra protegida (synchronized + @Transactional + SELECT ... FOR UPDATE),
 * patrón Observer, comprobante y reportes .txt.
 */
@Service
public class VentaService {

    /** Métodos de pago (los pagos en línea son simulados; en producción se conectaría una pasarela). */
    public static final Map<String, String> METODOS_PAGO = new LinkedHashMap<>();
    static {
        METODOS_PAGO.put("TARJETA", "Tarjeta crédito / débito");
        METODOS_PAGO.put("PSE", "PSE · débito bancario");
        METODOS_PAGO.put("NEQUI", "Nequi");
        METODOS_PAGO.put("DAVIPLATA", "Daviplata");
        METODOS_PAGO.put("CONTRA_ENTREGA", "Efectivo contra entrega");
        METODOS_PAGO.put("PAGO_TIENDA", "Pago en tienda al recoger");
    }

    public static final List<String> BANCOS = List.of("Bancolombia", "Davivienda", "Banco de Bogotá", "BBVA",
            "Banco de Occidente", "Banco Popular", "Scotiabank Colpatria", "Nu Colombia", "Otro banco");

    private static final DateTimeFormatter FECHA_ARCHIVO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter FECHA_TEXTO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    record DatosPedido(String metodo, String detallePago, String estadoPago, String tipoEntrega,
                               String direccion, String ciudad, String telefono, String notas) { }

    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleRepository;
    private final VarianteProductoRepository varianteRepository;
    private final ClienteRepository clienteRepository;
    private final ClienteService clienteService;
    private final VarianteProductoService varianteService;
    private final AlertaStockService alertaService;
    private final PedidoService pedidoService;
    private final CorreoEnviadoService correoService;
    private final ArchivoTxtUtil archivoTxt;
    private final VentaService self;

    /** Lista de observadores (Observer). Spring inyecta automáticamente todos los @Component que implementan CompraObserver. */
    private final List<CompraObserver> observadores = new CopyOnWriteArrayList<>();

    private final int pesosPorPunto;

    @Value("${glowlab.tienda.direccion:GlowLab Studio · Cra. 7 #45-12, Bogotá}")
    private String direccionTienda;

    public VentaService(VentaRepository ventaRepository, DetalleVentaRepository detalleRepository,
                        VarianteProductoRepository varianteRepository, ClienteRepository clienteRepository,
                        ClienteService clienteService, VarianteProductoService varianteService,
                        AlertaStockService alertaService, PedidoService pedidoService,
                        CorreoEnviadoService correoService, ArchivoTxtUtil archivoTxt,
                        List<CompraObserver> observadoresIniciales, @Lazy VentaService self,
                        @Value("${glowlab.puntos.pesos-por-punto:1000}") int pesosPorPunto) {
        this.ventaRepository = ventaRepository;
        this.detalleRepository = detalleRepository;
        this.varianteRepository = varianteRepository;
        this.clienteRepository = clienteRepository;
        this.clienteService = clienteService;
        this.varianteService = varianteService;
        this.alertaService = alertaService;
        this.pedidoService = pedidoService;
        this.correoService = correoService;
        this.archivoTxt = archivoTxt;
        this.self = self;
        this.pesosPorPunto = pesosPorPunto;
        observadoresIniciales.forEach(this::agregarObservador);
    }

    // =====================================================================
    //  OBSERVER (sujeto)
    // =====================================================================

    public void agregarObservador(CompraObserver observador) {
        observadores.add(observador);
    }

    public void quitarObservador(CompraObserver observador) {
        observadores.remove(observador);
    }

    private void notificarObservadores(CompraEvento evento) {
        observadores.forEach(obs -> {
            try {
                obs.onCompraConfirmada(evento);
            } catch (Exception e) {
                // Un observador con error no debe cancelar la venta ya confirmada
                System.err.println("Error en observador " + obs.nombre() + ": " + e.getMessage());
            }
        });
    }

    // =====================================================================
    //  CARRITO
    // =====================================================================

    public Map<String, Object> opcionesCheckout() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("metodosPago", METODOS_PAGO);
        r.put("bancos", BANCOS);
        r.put("direccionTienda", direccionTienda);
        return r;
    }

    /** Calcula el resumen del carrito (subtotal, descuentos, total y puntos) validando stock. */
    @Transactional(readOnly = true)
    public VentaDTO.ResumenCarrito calcularResumen(VentaDTO.SolicitudCompra solicitud, Integer idCliente) {
        List<VentaDTO.ItemSolicitud> items = solicitud.items() == null ? List.of() : solicitud.items();
        int combos = Math.max(0, solicitud.cantidadCombos());
        List<VentaDTO.ItemCarrito> lineas = new ArrayList<>();

        // 1) Productos sueltos (agrupados por variante con lambdas)
        Map<Integer, Integer> cantidades = items.stream()
                .filter(i -> i.cantidad() > 0)
                .collect(Collectors.groupingBy(VentaDTO.ItemSolicitud::idVariante, LinkedHashMap::new,
                        Collectors.summingInt(VentaDTO.ItemSolicitud::cantidad)));

        cantidades.forEach((idVariante, cantidad) -> {
            VarianteProductoDTO v = varianteService.buscar(idVariante)
                    .filter(VarianteProductoDTO::isActivo)
                    .orElseThrow(() -> new ResourceNotFoundException("El producto #" + idVariante + " ya no está disponible."));
            lineas.add(new VentaDTO.ItemCarrito(v.getIdVariante(), v.getProducto() + " - " + v.getTono(), v.getCodigoHex(),
                    cantidad, v.getPrecio(), v.getPrecio(), false));
        });

        // 2) Kit Top Ventas (cada pieza con el descuento del combo)
        if (combos > 0) {
            VarianteProductoDTO.ComboTopVentas combo = varianteService.comboTopVentas();
            if (combo.getVariantes().isEmpty()) {
                throw new BusinessConflictException("El Kit Top Ventas no está disponible en este momento.");
            }
            combo.getVariantes().forEach(v -> lineas.add(new VentaDTO.ItemCarrito(v.getIdVariante(),
                    v.getProducto() + " - " + v.getTono(), v.getCodigoHex(), combos,
                    v.getPrecio(), combo.precioPiezaEnCombo(v.getPrecio()), true)));
        }

        // 3) Validar stock: suma lo pedido por variante (suelto + combo)
        Map<Integer, Integer> totalPorVariante = lineas.stream()
                .collect(Collectors.groupingBy(VentaDTO.ItemCarrito::getIdVariante, Collectors.summingInt(VentaDTO.ItemCarrito::getCantidad)));
        totalPorVariante.forEach((idVariante, pedido) -> {
            VarianteProductoDTO v = varianteService.buscar(idVariante).orElseThrow();
            if (pedido > v.getStockActual()) {
                throw new BusinessConflictException(v.getStockActual() == 0
                        ? v.getProducto() + " (" + v.getTono() + ") está agotado."
                        : "Solo quedan " + v.getStockActual() + " unidades de " + v.getProducto() + " (" + v.getTono() + ").");
            }
        });

        // 4) Totales con lambdas (map + reduce)
        BigDecimal subtotal = lineas.stream().map(VentaDTO.ItemCarrito::getSubtotalBase).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal conCombo = lineas.stream().map(VentaDTO.ItemCarrito::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal descuentoCombo = subtotal.subtract(conCombo);

        // 5) Descuento por nivel de fidelidad
        ClienteDTO cliente = idCliente == null ? null : clienteService.buscarEntidad(idCliente)
                .filter(c -> !ClienteService.INVITADO.equals(c.getCodigoUnico())).map(clienteService::aDTO).orElse(null);
        BigDecimal porcentaje = cliente != null ? cliente.getPorcentajeDescuento() : BigDecimal.ZERO;
        BigDecimal descuentoNivel = conCombo.multiply(porcentaje).setScale(2, RoundingMode.HALF_UP);
        BigDecimal descuentoTotal = descuentoCombo.add(descuentoNivel).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.subtract(descuentoTotal).setScale(2, RoundingMode.HALF_UP);
        // Solo las cuentas registradas suman puntos (beneficio de crear un usuario)
        int puntos = cliente == null ? 0 : total.divide(BigDecimal.valueOf(pesosPorPunto), 0, RoundingMode.DOWN).intValue();

        return new VentaDTO.ResumenCarrito(lineas, combos, subtotal.setScale(2, RoundingMode.HALF_UP),
                descuentoCombo.setScale(2, RoundingMode.HALF_UP),
                cliente != null ? cliente.getNivel() : "SIN CUENTA", porcentaje, descuentoNivel,
                descuentoTotal, total, puntos, cliente);
    }

    // =====================================================================
    //  CONFIRMAR COMPRA (synchronized + @Transactional + Observer)
    // =====================================================================

    /**
     * Confirma la compra. El bloque synchronized garantiza que si dos clientes intentan
     * comprar las últimas unidades al mismo tiempo, uno espera al otro: el segundo
     * vuelve a validar el stock ya actualizado y recibe el mensaje de "agotado".
     *
     * Importante: la transacción (@Transactional en registrarVenta) se abre y se confirma (commit)
     * DENTRO del synchronized, así el siguiente hilo siempre ve el stock definitivo. Si algo falla
     * se hace rollback automático. Además se usa SELECT ... FOR UPDATE como segunda protección.
     */
    public VentaDTO.ResultadoCompra confirmarCompra(VentaDTO.SolicitudCompra solicitud, Integer idCliente) {
        // Con sesión: compra como cliente. Sin sesión: compra sin registrarse (se piden nombre y correo).
        boolean esInvitado = idCliente == null;
        Cliente cliente = esInvitado ? clienteService.invitado() : clienteService.entidad(idCliente);
        String nombreContacto;
        String emailContacto;
        if (esInvitado) {
            VentaDTO.Invitado inv = solicitud.invitado();
            if (inv == null || !tieneTexto(inv.nombre())) throw new InvalidDataException("Escribe tu nombre para comprar sin registrarte.");
            if (!CorreoUtil.esCorreoValido(inv.email())) throw new InvalidDataException("Escribe un correo válido para enviarte el seguimiento.");
            nombreContacto = recortar(inv.nombre(), 100);
            emailContacto = inv.email().trim().toLowerCase();
        } else {
            nombreContacto = cliente.getNombre();
            emailContacto = cliente.getEmail();
        }
        boolean carritoVacio = (solicitud.items() == null || solicitud.items().stream().noneMatch(i -> i.cantidad() > 0))
                && solicitud.cantidadCombos() <= 0;
        if (carritoVacio) {
            throw new BusinessRuleException("Tu carrito está vacío.");
        }

        DatosPedido datosPedido = validarPagoEntrega(solicitud.pago());

        Object[] resultado;
        synchronized (VarianteProductoService.CANDADO_STOCK) {
            resultado = self.registrarVenta(solicitud, esInvitado ? null : cliente.getIdCliente(), cliente.getIdCliente(),
                    datosPedido, nombreContacto, emailContacto);
        }
        int idVenta = (Integer) resultado[0];
        VentaDTO.ResumenCarrito resumen = (VentaDTO.ResumenCarrito) resultado[1];

        // Observer: fidelización (puntos/nivel), alertas de stock y correos de exclusivos
        notificarObservadores(new CompraEvento(idVenta, clienteService.aDTO(cliente), resumen.lineas(), resumen.total(),
                resumen.puntosGanados(), LocalDateTime.now()));

        Path comprobante = exportarComprobante(idVenta);
        ClienteDTO actualizado = clienteService.clientePorId(cliente.getIdCliente());
        PedidoDTO pedido = pedidoService.pedidoPorVenta(idVenta).orElse(null);
        if (pedido != null && emailContacto != null) {
            correoService.enviarAsync(esInvitado ? null : cliente.getIdCliente(), null, "CONFIRMACION", emailContacto,
                    "Recibimos tu pedido " + pedido.getCodigoSeguimiento() + " · GlowLab",
                    "Hola " + nombreContacto.split(" ")[0] + ",\n\n¡Gracias por tu compra!\n"
                            + "Código de seguimiento: " + pedido.getCodigoSeguimiento() + "\n"
                            + "Total: " + ArchivoTxtUtil.moneda(pedido.getTotal()) + " · " + pedido.getDetallePago() + "\n\n"
                            + (esInvitado ? "Compraste sin cuenta. Crea una en GlowLab y suma puntos, descuentos y alertas de productos exclusivos.\n"
                                          : "Ganaste " + resumen.puntosGanados() + " puntos GlowClub.\n")
                            + "\nRastrea tu pedido en GlowLab con tu código. 🌻");
        }
        return new VentaDTO.ResultadoCompra(idVenta, resumen, esInvitado ? null : actualizado, comprobante.getFileName().toString(), pedido);
    }

    /**
     * Parte transaccional de la compra: venta, detalles, pedido e historial se guardan juntos.
     * El trigger trg_after_insert_detalle_venta descuenta el stock y crea las alertas.
     */
    @Transactional
    public Object[] registrarVenta(VentaDTO.SolicitudCompra solicitud, Integer idClienteDescuento, int idClienteVenta,
                                   DatosPedido datosPedido, String nombreContacto, String emailContacto) {
        VentaDTO.ResumenCarrito r = calcularResumen(new VentaDTO.SolicitudCompra(null,
                solicitud.items(), solicitud.cantidadCombos(), null, null), idClienteDescuento);

        // Bloquea cada variante (FOR UPDATE) y vuelve a verificar el stock real
        Map<Integer, Integer> porVariante = r.lineas().stream()
                .collect(Collectors.groupingBy(VentaDTO.ItemCarrito::getIdVariante, Collectors.summingInt(VentaDTO.ItemCarrito::getCantidad)));
        porVariante.forEach((idVar, cant) -> {
            Integer stock = varianteRepository.stockBloqueando(idVar);
            if (stock == null || stock < cant) {
                throw new BusinessConflictException("Otro cliente acaba de comprar las últimas unidades. Actualiza tu carrito.");
            }
        });

        Venta venta = new Venta();
        venta.setCliente(clienteRepository.getReferenceById(idClienteVenta));
        venta.setSubtotal(r.subtotal());
        venta.setDescuento(r.descuentoTotal());
        venta.setTotal(r.total());
        venta.setPuntosGanados(r.puntosGanados());
        venta = ventaRepository.save(venta);

        for (VentaDTO.ItemCarrito l : r.lineas()) {
            DetalleVenta d = new DetalleVenta();
            d.setVenta(venta);
            d.setVariante(varianteRepository.getReferenceById(l.getIdVariante()));
            d.setCantidad(l.getCantidad());
            d.setPrecioUnitario(l.getPrecioUnitario());
            d.setSubtotal(l.getSubtotal());
            detalleRepository.save(d);
        }
        detalleRepository.flush();

        // Pedido: forma de pago, entrega y primer paso del seguimiento (misma transacción)
        Pedido pedido = pedidoService.crearPedido(venta, datosPedido.metodo(), datosPedido.detallePago(),
                datosPedido.estadoPago(), datosPedido.tipoEntrega(), datosPedido.direccion(), datosPedido.ciudad(),
                datosPedido.telefono(), datosPedido.notas(), nombreContacto, emailContacto);
        pedidoService.agregarHistorial(pedido, "RECIBIDO", "Pedido recibido · pago "
                + ("APROBADO".equals(datosPedido.estadoPago()) ? "aprobado" : "pendiente ("
                + METODOS_PAGO.get(datosPedido.metodo()).toLowerCase() + ")"));
        return new Object[]{venta.getIdVenta(), r};
    }

    // =====================================================================
    //  CHECKOUT: validación de forma de pago y entrega
    // =====================================================================

    private DatosPedido validarPagoEntrega(VentaDTO.PagoEntrega p) {
        if (p == null || !tieneTexto(p.metodoPago())) {
            throw new InvalidDataException("Elige una forma de pago.");
        }
        String metodo = p.metodoPago().trim().toUpperCase();
        if (!METODOS_PAGO.containsKey(metodo)) throw new InvalidDataException("Forma de pago no válida.");
        String entrega = tieneTexto(p.tipoEntrega()) ? p.tipoEntrega().trim().toUpperCase() : "";
        if (!entrega.equals("DOMICILIO") && !entrega.equals("RECOGER")) {
            throw new InvalidDataException("Elige si quieres envío a domicilio o recoger en tienda.");
        }
        if (metodo.equals("CONTRA_ENTREGA") && !entrega.equals("DOMICILIO")) {
            throw new BusinessRuleException("El pago contra entrega solo aplica para envíos a domicilio.");
        }
        if (metodo.equals("PAGO_TIENDA") && !entrega.equals("RECOGER")) {
            throw new BusinessRuleException("El pago en tienda solo aplica si recoges el pedido.");
        }

        String telefono = soloDigitos(p.telefono());
        if (telefono.length() < 7 || telefono.length() > 15) {
            throw new InvalidDataException("Escribe un teléfono de contacto válido.");
        }
        String direccion = null;
        String ciudad = null;
        if (entrega.equals("DOMICILIO")) {
            if (!tieneTexto(p.direccion()) || !tieneTexto(p.ciudad())) {
                throw new InvalidDataException("Para el envío escribe la dirección y la ciudad.");
            }
            direccion = recortar(p.direccion(), 150);
            ciudad = recortar(p.ciudad(), 60);
        }

        String detalle;
        switch (metodo) {
            case "NEQUI", "DAVIPLATA" -> {
                String cel = soloDigitos(p.telefonoPago());
                if (!cel.matches("3\\d{9}")) {
                    throw new InvalidDataException("Escribe el celular de " + METODOS_PAGO.get(metodo) + " (10 dígitos, empieza por 3).");
                }
                detalle = METODOS_PAGO.get(metodo) + " · " + cel.substring(0, 3) + " *** " + cel.substring(6);
            }
            case "PSE" -> {
                if (!tieneTexto(p.banco()) || !BANCOS.contains(p.banco().trim())) {
                    throw new InvalidDataException("Elige tu banco para pagar por PSE.");
                }
                detalle = "PSE · " + p.banco().trim();
            }
            case "TARJETA" -> detalle = "Tarjeta · pasarela segura (simulada)";
            default -> detalle = METODOS_PAGO.get(metodo);
        }
        String estadoPago = (metodo.equals("CONTRA_ENTREGA") || metodo.equals("PAGO_TIENDA")) ? "PENDIENTE" : "APROBADO";
        return new DatosPedido(metodo, detalle, estadoPago, entrega, direccion, ciudad, telefono, recortar(p.notas(), 255));
    }

    // =====================================================================
    //  EXPORTAR .txt (BufferedWriter)
    // =====================================================================

    @Transactional(readOnly = true)
    public Path exportarComprobante(int idVenta) {
        Venta venta = ventaRepository.buscarConCliente(idVenta)
                .orElseThrow(() -> new ResourceNotFoundException("La venta #" + idVenta + " no existe."));
        Cliente c = venta.getCliente();
        List<DetalleVenta> detalle = detalleRepository.detallesDeVenta(idVenta);

        List<String> l = new ArrayList<>();
        l.add(linea('=', 60));
        l.add("              ✿  GLOWLAB · COMPROBANTE DE VENTA  ✿");
        l.add(linea('=', 60));
        l.add("Venta N°: " + idVenta);
        l.add("Fecha:    " + fechaTexto(venta.getFechaVenta()));
        l.add("Cliente:  " + c.getNombre() + " (" + c.getCodigoUnico() + ") · Nivel " + c.getNivel());
        l.add(linea('-', 60));
        l.add(col("Producto", 30) + col("Cant", 6) + col("P. Unit", 12) + "Subtotal");
        l.add(linea('-', 60));
        detalle.forEach(d -> l.add(col(d.getVariante().getProducto().getNombre() + " " + d.getVariante().getTono(), 30)
                + col(d.getCantidad(), 6) + col(moneda(d.getPrecioUnitario()), 12) + moneda(d.getSubtotal())));
        l.add(linea('-', 60));
        l.add(col("Subtotal (precio normal):", 40) + moneda(venta.getSubtotal()));
        l.add(col("Descuentos (combo + nivel):", 40) + "- " + moneda(venta.getDescuento()));
        l.add(col("TOTAL PAGADO:", 40) + moneda(venta.getTotal()));
        l.add(col("Puntos ganados:", 40) + venta.getPuntosGanados());
        pedidoService.entidadPorVenta(idVenta).ifPresent(p -> {
            l.add(linea('-', 60));
            l.add("Seguimiento: " + p.getCodigoSeguimiento() + " · Estado: " + p.getEstado());
            l.add("Pago:        " + p.getDetallePago() + " (" + p.getEstadoPago() + ")");
            l.add("Entrega:     " + ("RECOGER".equals(p.getTipoEntrega()) ? "Recoger en " + direccionTienda
                    : "Domicilio · " + p.getDireccion() + ", " + p.getCiudad()));
        });
        l.add(linea('=', 60));
        l.add("        ¡Gracias por brillar con GlowLab! ☀");
        return archivoTxt.escribirArchivo("comprobante_venta_" + idVenta + ".txt", l);
    }

    /** tipo: "stock", "ventas" o "alertas" */
    @Transactional(readOnly = true)
    public Path exportarReporte(String tipo) {
        String marca = LocalDateTime.now().format(FECHA_ARCHIVO);
        return switch (tipo) {
            case "stock" -> archivoTxt.escribirArchivo("reporte_stock_" + marca + ".txt", lineasReporteStock());
            case "ventas" -> archivoTxt.escribirArchivo("reporte_ventas_" + marca + ".txt", lineasReporteVentas());
            case "alertas" -> archivoTxt.escribirArchivo("reporte_alertas_" + marca + ".txt", lineasReporteAlertas());
            default -> throw new InvalidDataException("Tipo de reporte no válido: " + tipo);
        };
    }

    private List<String> lineasReporteStock() {
        List<VarianteProductoDTO> inv = varianteService.inventario();
        List<String> l = encabezado("REPORTE DE STOCK", 92);
        l.add(col("SKU", 12) + col("Producto", 28) + col("Tono", 16) + col("Stock", 7) + col("Mín", 6)
                + col("Vence", 12) + "Estado");
        l.add(linea('-', 92));
        inv.forEach(v -> l.add(col(v.getCodigoSku(), 12) + col(v.getProducto(), 28) + col(v.getTono(), 16)
                + col(v.getStockActual(), 7) + col(v.getStockMinimo(), 6) + col(v.getFechaVencimiento(), 12)
                + v.getEstadoStock()));
        l.add(linea('-', 92));
        l.add("Variantes: " + inv.size()
                + " · Stock bajo: " + inv.stream().filter(VarianteProductoDTO::isStockBajo).count()
                + " · Unidades totales: " + inv.stream().mapToInt(VarianteProductoDTO::getStockActual).sum());
        return l;
    }

    private List<String> lineasReporteVentas() {
        List<Venta> ventas = ventaRepository.listarConCliente();
        List<String> l = encabezado("REPORTE DE VENTAS / CIERRE", 90);
        l.add(col("N°", 6) + col("Fecha", 18) + col("Cliente", 24) + col("Subtotal", 14) + col("Desc.", 12)
                + col("Total", 12) + "Pts");
        l.add(linea('-', 90));
        ventas.forEach(v -> l.add(col(v.getIdVenta(), 6) + col(fechaTexto(v.getFechaVenta()), 18)
                + col(v.getCliente().getNombre(), 24) + col(moneda(v.getSubtotal()), 14) + col(moneda(v.getDescuento()), 12)
                + col(moneda(v.getTotal()), 12) + v.getPuntosGanados()));
        BigDecimal total = ventas.stream().map(Venta::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        double promedio = ventas.stream().mapToDouble(v -> v.getTotal().doubleValue()).average().orElse(0);
        l.add(linea('-', 90));
        l.add("Ventas: " + ventas.size() + " · Total vendido: " + moneda(total)
                + " · Ticket promedio: " + moneda(BigDecimal.valueOf(promedio)));
        return l;
    }

    private List<String> lineasReporteAlertas() {
        List<AlertaStockDTO> alertas = alertaService.alertas("todas");
        List<String> l = encabezado("REPORTE DE ALERTAS DE STOCK", 90);
        alertas.forEach(a -> l.add((a.isAtendida() ? "[✓] " : "[!] ") + fechaTexto(a.getFechaAlerta())
                + " · " + a.getMensaje() + " · stock actual: " + a.getStockActual()));
        l.add(linea('-', 90));
        l.add("Pendientes: " + alertas.stream().filter(a -> !a.isAtendida()).count()
                + " · Atendidas: " + alertas.stream().filter(AlertaStockDTO::isAtendida).count());
        return l;
    }

    private List<String> encabezado(String titulo, int ancho) {
        List<String> l = new ArrayList<>();
        l.add(linea('=', ancho));
        l.add("GLOWLAB · " + titulo);
        l.add("Generado: " + LocalDateTime.now().format(FECHA_TEXTO));
        l.add(linea('=', ancho));
        return l;
    }

    private String fechaTexto(LocalDateTime fecha) {
        return fecha == null ? "null" : fecha.format(FECHA_TEXTO);
    }
}
