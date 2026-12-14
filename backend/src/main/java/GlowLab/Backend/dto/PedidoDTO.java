package GlowLab.Backend.dto;

import jakarta.validation.constraints.NotBlank;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Pedido de una compra, con su entrega, pago, productos e historial de estados.
 * <p>
 * <b>Salida</b> del seguimiento público (GET /api/pedidos/{codigo}), de los pedidos de la clienta
 * (GET /api/clientes/yo/pedidos) y del panel (GET /api/admin/pedidos). No se valida: lo arma el servidor a partir de la base de datos.
 * El record {@link EstadoDatos} es la <b>entrada</b> con la que el admin cambia el estado.
 */
public class PedidoDTO {

    /** Identificador del pedido. Ejemplo: {@code 6}. */
    private int idPedido;
    /** Venta a la que pertenece (sirve para descargar el comprobante). Ejemplo: {@code 6}. */
    private int idVenta;
    /** Código público para seguir el pedido sin iniciar sesión. Ejemplo: {@code "GLW-7K2Q9M"}. */
    private String codigoSeguimiento;
    /** Código de la clienta, o {@code "INVITADO"} si compró sin cuenta. Ejemplo: {@code "GLOW-1042"}. */
    private String codigoCliente;
    /** Nombre de la cuenta que compró. Ejemplo: {@code "Laura Gómez"}. */
    private String nombreCliente;
    /** Forma de pago: TARJETA, PSE, NEQUI, DAVIPLATA, CONTRA_ENTREGA o PAGO_TIENDA. Ejemplo: {@code "NEQUI"}. */
    private String metodoPago;
    /** Detalle legible del pago (sin datos sensibles). Ejemplo: {@code "Nequi ****4567"}. */
    private String detallePago;
    /** APROBADO, PENDIENTE (contra entrega o pago en tienda) o REEMBOLSADO. */
    private String estadoPago;
    /** {@code DOMICILIO} o {@code RECOGER} (en la tienda). */
    private String tipoEntrega;
    /** Dirección de envío (solo domicilio). Ejemplo: {@code "Calle 10 # 20-30"}. */
    private String direccion;
    /** Ciudad de envío. Ejemplo: {@code "Bogotá"}. */
    private String ciudad;
    /** Teléfono para la entrega. Ejemplo: {@code "3001234567"}. */
    private String telefono;
    /** Indicaciones para la entrega (opcional). Ejemplo: {@code "Portería, apto 501"}. */
    private String notas;
    /** Nombre de quien compra (también si compra sin registrarse). Ejemplo: {@code "Laura Gómez"}. */
    private String nombreContacto;
    /** Correo de quien compra. Ejemplo: {@code "laura@correo.com"}. */
    private String emailContacto;
    /** true si la compra se hizo sin cuenta. */
    private boolean invitado;
    /** Estado: RECIBIDO, PREPARANDO, ENVIADO, ENTREGADO o CANCELADO. */
    private String estado;
    /** Total pagado, en pesos. Ejemplo: {@code 135550.00}. */
    private BigDecimal total;
    /** Puntos que sumó la compra. Ejemplo: {@code 135}. */
    private int puntosGanados;
    /** Unidades compradas en total. Ejemplo: {@code 3}. */
    private int cantidadArticulos;
    /** Fecha y hora de la compra. Ejemplo: {@code "2026-12-07T14:02:00"}. */
    private LocalDateTime fechaPedido;
    /** Último cambio de estado. Ejemplo: {@code "2026-12-08T09:30:00"}. */
    private LocalDateTime fechaActualizacion;
    /** Productos del pedido. */
    private List<Item> items = new ArrayList<>();
    /** Cambios de estado, del más antiguo al más reciente. */
    private List<Historial> historial = new ArrayList<>();

    public PedidoDTO() {
    }

    /** Paso de la barra de seguimiento: 0 RECIBIDO, 1 PREPARANDO, 2 ENVIADO, 3 ENTREGADO, -1 CANCELADO. */
    public int getPaso() {
        return switch (estado == null ? "" : estado) {
            case "RECIBIDO" -> 0;
            case "PREPARANDO" -> 1;
            case "ENVIADO" -> 2;
            case "ENTREGADO" -> 3;
            default -> -1;
        };
    }

    /** true mientras el pedido no esté ENTREGADO ni CANCELADO. */
    public boolean isActivo() {
        return !"ENTREGADO".equals(estado) && !"CANCELADO".equals(estado);
    }

    public int getIdPedido() { return idPedido; }
    public void setIdPedido(int idPedido) { this.idPedido = idPedido; }
    public int getIdVenta() { return idVenta; }
    public void setIdVenta(int idVenta) { this.idVenta = idVenta; }
    public String getCodigoSeguimiento() { return codigoSeguimiento; }
    public void setCodigoSeguimiento(String codigoSeguimiento) { this.codigoSeguimiento = codigoSeguimiento; }
    public String getCodigoCliente() { return codigoCliente; }
    public void setCodigoCliente(String codigoCliente) { this.codigoCliente = codigoCliente; }
    public String getNombreCliente() { return nombreCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }
    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }
    public String getDetallePago() { return detallePago; }
    public void setDetallePago(String detallePago) { this.detallePago = detallePago; }
    public String getEstadoPago() { return estadoPago; }
    public void setEstadoPago(String estadoPago) { this.estadoPago = estadoPago; }
    public String getTipoEntrega() { return tipoEntrega; }
    public void setTipoEntrega(String tipoEntrega) { this.tipoEntrega = tipoEntrega; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }
    public String getNombreContacto() { return nombreContacto; }
    public void setNombreContacto(String nombreContacto) { this.nombreContacto = nombreContacto; }
    public String getEmailContacto() { return emailContacto; }
    public void setEmailContacto(String emailContacto) { this.emailContacto = emailContacto; }
    public boolean isInvitado() { return invitado; }
    public void setInvitado(boolean invitado) { this.invitado = invitado; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public int getPuntosGanados() { return puntosGanados; }
    public void setPuntosGanados(int puntosGanados) { this.puntosGanados = puntosGanados; }
    public int getCantidadArticulos() { return cantidadArticulos; }
    public void setCantidadArticulos(int cantidadArticulos) { this.cantidadArticulos = cantidadArticulos; }
    public LocalDateTime getFechaPedido() { return fechaPedido; }
    public void setFechaPedido(LocalDateTime fechaPedido) { this.fechaPedido = fechaPedido; }
    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(LocalDateTime fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }
    public List<Item> getItems() { return items; }
    public void setItems(List<Item> items) { this.items = items; }
    public List<Historial> getHistorial() { return historial; }
    public void setHistorial(List<Historial> historial) { this.historial = historial; }

    // ---- Datos que llegan o salen con este recurso
    // Las anotaciones de Jakarta Validation solo revisan FORMATO/ENTRADA (obligatorio, longitud, patrón, rango).
    // Si fallan, el controller ni siquiera llama al service y se responde 400 Bad Request con un
    // ValidationProblemDetail (errors: campo -> mensajes). Las REGLAS DE NEGOCIO (existencia, duplicados,
    // estados, stock, plazos) se validan en el service y responden 404 / 409 / 422.

    /**
     * <b>Entrada</b> para cambiar el estado de un pedido (PUT /api/admin/pedidos/{id}/estado, requiere Bearer de ADMIN).
     *
     * @param estado Nuevo estado. Obligatorio. Si la transición está permitida (p. ej. RECIBIDO → PREPARANDO) lo decide
     *               el service (409 si no). Ejemplo: {@code "ENVIADO"}.
     * @param nota   Nota para el historial y el correo a la clienta (opcional). Ejemplo: {@code "Sale con Servientrega, guía 123"}.
     */
    public record EstadoDatos(
            @NotBlank(message = "Elige el nuevo estado del pedido.") String estado,
            String nota) { }

    /**
     * <b>Salida</b>: un producto dentro del pedido.
     *
     * @param idDetalle      Línea de la venta (en el JSON: {@code id_detalle}); se usa para pedir devoluciones. Ejemplo: {@code 14}.
     * @param cantidad       Unidades compradas. Ejemplo: {@code 2}.
     * @param precioUnitario Precio cobrado por unidad (en el JSON: {@code precio_unitario}). Ejemplo: {@code 45000.00}.
     * @param subtotal       cantidad × precio unitario. Ejemplo: {@code 90000.00}.
     * @param tono           Tono. Ejemplo: {@code "Nude Rosé"}.
     * @param codigoHex      Color del tono (en el JSON: {@code codigo_hex}). Ejemplo: {@code "#E7A64B"}.
     * @param imagenUrl      Foto del tono, si tiene (en el JSON: {@code imagen_url}).
     * @param producto       Nombre del producto. Ejemplo: {@code "Labial Líquido Velvet"}.
     * @param devuelto       Unidades de esta línea ya devueltas o en devolución. Ejemplo: {@code 0}.
     */
    public record Item(@JsonProperty("id_detalle") int idDetalle,
            int cantidad,
            @JsonProperty("precio_unitario") BigDecimal precioUnitario,
            BigDecimal subtotal,
            String tono,
            @JsonProperty("codigo_hex") String codigoHex,
            @JsonProperty("imagen_url") String imagenUrl,
            String producto,
            int devuelto) { }

    /**
     * <b>Salida</b>: un cambio de estado del pedido.
     *
     * @param estado Estado al que pasó. Ejemplo: {@code "PREPARANDO"}.
     * @param nota   Nota del cambio (opcional). Ejemplo: {@code "Empacando tu pedido"}.
     * @param fecha  Fecha y hora del cambio. Ejemplo: {@code "2026-12-08T09:30:00"}.
     */
    public record Historial(String estado, String nota, LocalDateTime fecha) { }
}
