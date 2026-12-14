package GlowLab.Backend.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Carrito, compra y su resultado. Contenedor de los records del checkout.
 * <p>
 * <b>Entradas</b>: {@link SolicitudCompra} (con {@link ItemSolicitud}, {@link PagoEntrega} e {@link Invitado}) para
 * POST /api/carrito/resumen y POST /api/compras. Son públicas: con Bearer de CLIENTE se aplica su descuento de nivel.
 * No llevan anotaciones de Jakarta Validation a propósito: cada dato depende de otro (nombre y correo solo sin
 * sesión, celular solo con Nequi/Daviplata, banco solo con PSE, dirección solo con envío) y lo revisa VentaService
 * (400 si falta un dato, 422 si no se cumple una regla, 409 si ya no hay stock).
 * <p>
 * <b>Salidas</b>: {@link ResumenCarrito}, {@link ResultadoCompra} e {@link ItemCarrito}.
 */
public final class VentaDTO {

    private VentaDTO() { }

    /** <b>Salida</b>: una línea del carrito ya calculada por el servidor. */
    public static class ItemCarrito {

        /** Tono. Ejemplo: {@code 7}. */
        private int idVariante;
        /** Producto y tono. Ejemplo: {@code "Labial Líquido Velvet - Nude Rosé"}. */
        private String descripcion;
        /** Color del tono. Ejemplo: {@code "#E7A64B"}. */
        private String codigoHex;
        /** Unidades. Ejemplo: {@code 2}. */
        private int cantidad;
        /** Precio normal por unidad. Ejemplo: {@code 45000.00}. */
        private BigDecimal precioBase;
        /** Precio cobrado por unidad (con el descuento del kit, si aplica). Ejemplo: {@code 40500.00}. */
        private BigDecimal precioUnitario;
        /** true si la línea es parte de un Kit Top Ventas. */
        private boolean enCombo;

        public ItemCarrito() {
        }

        public ItemCarrito(int idVariante, String descripcion, String codigoHex, int cantidad,
                           BigDecimal precioBase, BigDecimal precioUnitario, boolean enCombo) {
            this.idVariante = idVariante;
            this.descripcion = descripcion;
            this.codigoHex = codigoHex;
            this.cantidad = cantidad;
            this.precioBase = precioBase;
            this.precioUnitario = precioUnitario;
            this.enCombo = enCombo;
        }

        /** cantidad × precio normal. Ejemplo: {@code 90000.00}. */
        public BigDecimal getSubtotalBase() {
            return precioBase.multiply(BigDecimal.valueOf(cantidad));
        }

        /** cantidad × precio cobrado. Ejemplo: {@code 81000.00}. */
        public BigDecimal getSubtotal() {
            return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
        }

        public int getIdVariante() { return idVariante; }
        public void setIdVariante(int idVariante) { this.idVariante = idVariante; }
        public String getDescripcion() { return descripcion; }
        public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
        public String getCodigoHex() { return codigoHex; }
        public void setCodigoHex(String codigoHex) { this.codigoHex = codigoHex; }
        public int getCantidad() { return cantidad; }
        public void setCantidad(int cantidad) { this.cantidad = cantidad; }
        public BigDecimal getPrecioBase() { return precioBase; }
        public void setPrecioBase(BigDecimal precioBase) { this.precioBase = precioBase; }
        public BigDecimal getPrecioUnitario() { return precioUnitario; }
        public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }
        public boolean isEnCombo() { return enCombo; }
        public void setEnCombo(boolean enCombo) { this.enCombo = enCombo; }
    }

    /**
     * <b>Entrada</b>: un tono del carrito y su cantidad.
     *
     * @param idVariante Tono. Si ya no existe: 404. Ejemplo: {@code 7}.
     * @param cantidad   Unidades; las líneas con 0 o menos se ignoran. Si supera el stock: 409. Ejemplo: {@code 2}.
     */
    public record ItemSolicitud(int idVariante, int cantidad) { }

    /**
     * <b>Entrada</b>: forma de pago y entrega (solo al confirmar la compra).
     *
     * @param metodoPago   TARJETA, PSE, NEQUI, DAVIPLATA, CONTRA_ENTREGA o PAGO_TIENDA. Obligatorio. Ejemplo: {@code "NEQUI"}.
     * @param telefonoPago Celular de la cuenta Nequi/Daviplata (10 dígitos; obligatorio con esos métodos). Ejemplo: {@code "3001234567"}.
     * @param banco        Banco (obligatorio con PSE; uno de GET /api/checkout/opciones). Ejemplo: {@code "Bancolombia"}.
     * @param tipoEntrega  {@code DOMICILIO} o {@code RECOGER}. CONTRA_ENTREGA solo con DOMICILIO (422). Ejemplo: {@code "DOMICILIO"}.
     * @param direccion    Dirección (obligatoria con DOMICILIO). Ejemplo: {@code "Calle 10 # 20-30"}.
     * @param ciudad       Ciudad (obligatoria con DOMICILIO). Ejemplo: {@code "Bogotá"}.
     * @param telefono     Teléfono para la entrega (obligatorio con DOMICILIO). Ejemplo: {@code "3001234567"}.
     * @param notas        Indicaciones (opcional). Ejemplo: {@code "Portería, apto 501"}.
     */
    public record PagoEntrega(String metodoPago, String telefonoPago, String banco, String tipoEntrega,
            String direccion, String ciudad, String telefono, String notas) { }

    /**
     * <b>Entrada</b>: datos de quien compra sin cuenta (obligatorio si no hay Bearer de CLIENTE).
     *
     * @param nombre   Nombre. Obligatorio sin sesión. Ejemplo: {@code "Ana Ruiz"}.
     * @param email    Correo para la confirmación. Obligatorio sin sesión, con formato de correo. Ejemplo: {@code "ana@correo.com"}.
     * @param telefono Celular (opcional). Ejemplo: {@code "3109876543"}.
     */
    public record Invitado(String nombre, String email, String telefono) { }

    /**
     * <b>Entrada</b> del resumen del carrito (POST /api/carrito/resumen, sin pago) y de la compra
     * (POST /api/compras, con pago).
     *
     * @param codigoCliente  No se usa para identificar a la clienta (eso lo hace el token); se conserva por compatibilidad. Ejemplo: {@code null}.
     * @param items          Tonos y cantidades. Al menos uno, o un kit. Ejemplo: {@code [{"idVariante":7,"cantidad":2}]}.
     * @param cantidadCombos Cuántos Kit Top Ventas lleva (0 o más). Ejemplo: {@code 1}.
     * @param pago           Pago y entrega (solo al confirmar la compra).
     * @param invitado       Datos de quien compra sin cuenta (solo sin sesión).
     */
    public record SolicitudCompra(String codigoCliente, List<ItemSolicitud> items, int cantidadCombos,
            PagoEntrega pago, Invitado invitado) { }

    /**
     * <b>Salida</b>: carrito calculado por el servidor (precios, descuentos y puntos).
     *
     * @param lineas          Líneas del carrito.
     * @param cantidadCombos  Kits incluidos. Ejemplo: {@code 1}.
     * @param subtotal        Suma a precio normal. Ejemplo: {@code 151000.00}.
     * @param descuentoCombo  Descuento por los kits. Ejemplo: {@code 0.00}.
     * @param nivel           Nivel de la clienta con sesión (null sin sesión). Ejemplo: {@code "ORO"}.
     * @param porcentajeNivel Descuento del nivel. Ejemplo: {@code 0.10}.
     * @param descuentoNivel  Valor descontado por el nivel. Ejemplo: {@code 15100.00}.
     * @param descuentoTotal  Suma de descuentos. Ejemplo: {@code 15450.00}.
     * @param total           Total a pagar. Ejemplo: {@code 135550.00}.
     * @param puntosGanados   Puntos que sumará (0 sin sesión). Ejemplo: {@code 135}.
     * @param cliente         Clienta con sesión (null sin sesión).
     */
    public record ResumenCarrito(List<ItemCarrito> lineas, int cantidadCombos, BigDecimal subtotal,
            BigDecimal descuentoCombo, String nivel, BigDecimal porcentajeNivel,
            BigDecimal descuentoNivel, BigDecimal descuentoTotal, BigDecimal total,
            int puntosGanados, ClienteDTO cliente) { }

    /**
     * <b>Salida</b> de POST /api/compras: la compra confirmada.
     *
     * @param idVenta            Venta creada. Ejemplo: {@code 6}.
     * @param resumen            Resumen con el que se cobró.
     * @param clienteActualizado Clienta con sus puntos y nivel ya actualizados (null sin sesión).
     * @param archivoComprobante Nombre del comprobante .txt generado. Ejemplo: {@code "comprobante_6_20261207_140200.txt"}.
     * @param pedido             Pedido creado, con su código de seguimiento.
     */
    public record ResultadoCompra(int idVenta, ResumenCarrito resumen, ClienteDTO clienteActualizado,
            String archivoComprobante, PedidoDTO pedido) { }
}
