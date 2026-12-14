package GlowLab.Backend.entity;

import jakarta.persistence.*;

/**
 * Entidad intermedia devolución - detalle de venta, con la cantidad devuelta.
 * Tabla: devolucion_items
 */
@Entity
@Table(name = "devolucion_items")
public class DevolucionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item", nullable = false)
    private Integer idItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_devolucion", nullable = false)
    private Devolucion devolucion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_detalle", nullable = false)
    private DetalleVenta detalle;

    @Column(name = "cantidad", nullable = false)
    private int cantidad;

    public Integer getIdItem() { return idItem; }
    public void setIdItem(Integer idItem) { this.idItem = idItem; }

    public Devolucion getDevolucion() { return devolucion; }
    public void setDevolucion(Devolucion devolucion) { this.devolucion = devolucion; }

    public DetalleVenta getDetalle() { return detalle; }
    public void setDetalle(DetalleVenta detalle) { this.detalle = detalle; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
}
