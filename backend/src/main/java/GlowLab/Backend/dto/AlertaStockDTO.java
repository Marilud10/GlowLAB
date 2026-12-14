package GlowLab.Backend.dto;

import java.time.LocalDateTime;

/**
 * Alerta de stock bajo de un tono (la genera el Observer AlertaStockObserver después de una compra).
 * <p>
 * <b>Salida</b> de GET /api/admin/alertas (requiere Bearer de ADMIN). No se valida: lo arma el servidor a partir de la base de datos.
 */
public class AlertaStockDTO {

    /** Identificador de la alerta. Ejemplo: {@code 12}. */
    private int idAlerta;
    /** Tono afectado. Ejemplo: {@code 7}. */
    private int idVariante;
    /** SKU del tono. Ejemplo: {@code "LAB-VEL-01"}. */
    private String codigoSku;
    /** Nombre del producto. Ejemplo: {@code "Labial Líquido Velvet"}. */
    private String producto;
    /** Nombre del tono. Ejemplo: {@code "Nude Rosé"}. */
    private String tono;
    /** Unidades que quedaban cuando se generó la alerta. Ejemplo: {@code 2}. */
    private int stockActual;
    /** Mínimo configurado para el tono. Ejemplo: {@code 5}. */
    private int stockMinimo;
    /** Texto de la alerta. Ejemplo: {@code "Quedan 2 unidades (mínimo 5)"}. */
    private String mensaje;
    /** Fecha y hora de la alerta. Ejemplo: {@code "2026-12-07T14:02:00"}. */
    private LocalDateTime fechaAlerta;
    /** true si el admin ya la marcó como atendida. */
    private boolean atendida;

    public AlertaStockDTO() {
    }

    public int getIdAlerta() { return idAlerta; }
    public void setIdAlerta(int idAlerta) { this.idAlerta = idAlerta; }
    public int getIdVariante() { return idVariante; }
    public void setIdVariante(int idVariante) { this.idVariante = idVariante; }
    public String getCodigoSku() { return codigoSku; }
    public void setCodigoSku(String codigoSku) { this.codigoSku = codigoSku; }
    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }
    public String getTono() { return tono; }
    public void setTono(String tono) { this.tono = tono; }
    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }
    public int getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public LocalDateTime getFechaAlerta() { return fechaAlerta; }
    public void setFechaAlerta(LocalDateTime fechaAlerta) { this.fechaAlerta = fechaAlerta; }
    public boolean isAtendida() { return atendida; }
    public void setAtendida(boolean atendida) { this.atendida = atendida; }
}
