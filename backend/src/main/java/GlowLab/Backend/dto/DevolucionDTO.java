package GlowLab.Backend.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Solicitud de devolución de productos de un pedido entregado.
 * <p>
 * <b>Salida</b> de GET /api/clientes/yo/devoluciones y de GET /api/admin/devoluciones. No se valida: lo arma el servidor a partir de la base de datos.
 * Los records {@link Solicitud} (clienta) y {@link Respuesta} (admin) son las <b>entradas</b>.
 */
public class DevolucionDTO {

    /** Identificador de la devolución. Ejemplo: {@code 4}. */
    private int idDevolucion;
    /** Pedido del que se devuelven productos. Ejemplo: {@code 6}. */
    private int idPedido;
    /** Código del pedido. Ejemplo: {@code "GLW-7K2Q9M"}. */
    private String codigoSeguimiento;
    /** Clienta que la pidió. Ejemplo: {@code 11}. */
    private int idCliente;
    /** Nombre de la clienta. Ejemplo: {@code "Laura Gómez"}. */
    private String nombreCliente;
    /** Código de la clienta. Ejemplo: {@code "GLOW-1042"}. */
    private String codigoCliente;
    /** Motivo elegido. Ejemplo: {@code "El tono no es el que esperaba"}. */
    private String motivo;
    /** Comentario de la clienta (opcional). Ejemplo: {@code "Caja rota"}. */
    private String comentario;
    /** SOLICITADA, APROBADA, RECHAZADA o REEMBOLSADA. */
    private String estado;
    /** Respuesta del admin (opcional; obligatoria al rechazar). Ejemplo: {@code "Aprobada, envía el producto"}. */
    private String respuesta;
    /** true si las unidades volvieron al inventario al aprobarla. */
    private boolean reingresado;
    /** Valor a reembolsar, en pesos. Ejemplo: {@code 45000.00}. */
    private BigDecimal monto;
    /** Fecha y hora de la solicitud. Ejemplo: {@code "2026-12-09T11:00:00"}. */
    private LocalDateTime fechaSolicitud;
    /** Fecha y hora de la última respuesta del admin (null si no ha respondido). */
    private LocalDateTime fechaRespuesta;
    /** Productos y cantidades a devolver. */
    private List<Item> items = new ArrayList<>();

    public DevolucionDTO() {
    }

    public int getIdDevolucion() { return idDevolucion; }
    public void setIdDevolucion(int idDevolucion) { this.idDevolucion = idDevolucion; }
    public int getIdPedido() { return idPedido; }
    public void setIdPedido(int idPedido) { this.idPedido = idPedido; }
    public String getCodigoSeguimiento() { return codigoSeguimiento; }
    public void setCodigoSeguimiento(String codigoSeguimiento) { this.codigoSeguimiento = codigoSeguimiento; }
    public int getIdCliente() { return idCliente; }
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }
    public String getNombreCliente() { return nombreCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }
    public String getCodigoCliente() { return codigoCliente; }
    public void setCodigoCliente(String codigoCliente) { this.codigoCliente = codigoCliente; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }
    public boolean isReingresado() { return reingresado; }
    public void setReingresado(boolean reingresado) { this.reingresado = reingresado; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public LocalDateTime getFechaRespuesta() { return fechaRespuesta; }
    public void setFechaRespuesta(LocalDateTime fechaRespuesta) { this.fechaRespuesta = fechaRespuesta; }
    public List<Item> getItems() { return items; }
    public void setItems(List<Item> items) { this.items = items; }

    // ---- Datos que llegan o salen con este recurso
    // Las anotaciones de Jakarta Validation solo revisan FORMATO/ENTRADA (obligatorio, longitud, patrón, rango).
    // Si fallan, el controller ni siquiera llama al service y se responde 400 Bad Request con un
    // ValidationProblemDetail (errors: campo -> mensajes). Las REGLAS DE NEGOCIO (existencia, duplicados,
    // estados, stock, plazos) se validan en el service y responden 404 / 409 / 422.

    /**
     * <b>Entrada</b>: una línea del pedido y cuántas unidades devolver.
     *
     * @param idDetalle Línea del pedido ({@code id_detalle} de {@link PedidoDTO.Item}). Que pertenezca al pedido lo revisa el service (422).
     *                  Ejemplo: {@code 14}.
     * @param cantidad  Unidades a devolver; las líneas con 0 se ignoran. No puede superar lo comprado (422). Ejemplo: {@code 1}.
     */
    public record ItemSolicitud(int idDetalle, int cantidad) { }

    /**
     * <b>Entrada</b> con la que la clienta pide una devolución (POST /api/clientes/yo/devoluciones, requiere Bearer de CLIENTE).
     *
     * @param idPedido   Pedido. Obligatorio, mayor que 0. Debe ser suyo (404) y estar ENTREGADO dentro del plazo (409/422).
     *                   Ejemplo: {@code 6}.
     * @param items      Productos a devolver. Al menos uno. Ejemplo: {@code [{"idDetalle":14,"cantidad":1}]}.
     * @param motivo     Motivo. Obligatorio; debe ser uno de GET /api/opciones-postventa. Ejemplo: {@code "El tono no es el que esperaba"}.
     * @param comentario Comentario (opcional). Ejemplo: {@code "Caja rota"}.
     */
    public record Solicitud(
            @Positive(message = "No encontramos ese pedido en tu cuenta.") int idPedido,
            @NotEmpty(message = "Elige al menos un producto y la cantidad a devolver.") List<ItemSolicitud> items,
            @NotBlank(message = "Elige el motivo de la devolución.") String motivo,
            String comentario) { }

    /**
     * <b>Entrada</b> con la que el admin responde una devolución (PUT /api/admin/devoluciones/{id}, requiere Bearer de ADMIN).
     *
     * @param accion     Obligatoria: APROBAR, RECHAZAR o REEMBOLSAR (sin importar mayúsculas). Si se puede desde el estado
     *                   actual lo decide el service (409). Ejemplo: {@code "APROBAR"}.
     * @param respuesta  Mensaje para la clienta (opcional; obligatorio al RECHAZAR). Ejemplo: {@code "Aprobada, envía el producto"}.
     * @param reingresar Al aprobar, devolver las unidades al inventario (opcional). Ejemplo: {@code true}.
     */
    public record Respuesta(
            @NotNull(message = "Acción no válida.")
            @Pattern(regexp = "(?i)\\s*(APROBAR|RECHAZAR|REEMBOLSAR)\\s*", message = "Acción no válida.") String accion,
            String respuesta,
            Boolean reingresar) { }

    /**
     * <b>Salida</b>: un producto dentro de la devolución.
     *
     * @param idDetalle      Línea del pedido (en el JSON: {@code id_detalle}). Ejemplo: {@code 14}.
     * @param cantidad       Unidades a devolver. Ejemplo: {@code 1}.
     * @param precioUnitario Precio pagado por unidad (en el JSON: {@code precio_unitario}). Ejemplo: {@code 45000.00}.
     * @param idVariante     Tono (en el JSON: {@code id_variante}). Ejemplo: {@code 7}.
     * @param tono           Nombre del tono. Ejemplo: {@code "Nude Rosé"}.
     * @param codigoHex      Color del tono (en el JSON: {@code codigo_hex}). Ejemplo: {@code "#E7A64B"}.
     * @param imagenUrl      Foto del tono, si tiene (en el JSON: {@code imagen_url}).
     * @param producto       Nombre del producto. Ejemplo: {@code "Labial Líquido Velvet"}.
     */
    public record Item(@JsonProperty("id_detalle") int idDetalle,
            int cantidad,
            @JsonProperty("precio_unitario") BigDecimal precioUnitario,
            @JsonProperty("id_variante") int idVariante,
            String tono,
            @JsonProperty("codigo_hex") String codigoHex,
            @JsonProperty("imagen_url") String imagenUrl,
            String producto) { }
}
