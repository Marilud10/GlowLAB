package GlowLab.Backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

/**
 * Pedido de una venta: forma de pago, entrega y estado de seguimiento.
 * Tabla: pedidos
 */
@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido", nullable = false)
    private Integer idPedido;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_venta", nullable = false, unique = true)
    private Venta venta;

    @Column(name = "codigo_seguimiento", nullable = false, length = 20)
    private String codigoSeguimiento;

    @Column(name = "metodo_pago", nullable = false, length = 30)
    private String metodoPago;

    @Column(name = "detalle_pago", length = 100)
    private String detallePago;

    @Column(name = "estado_pago", nullable = false, columnDefinition = "ENUM('APROBADO','PENDIENTE','REEMBOLSADO') NOT NULL DEFAULT 'PENDIENTE'")
    private String estadoPago;

    @Column(name = "tipo_entrega", nullable = false, columnDefinition = "ENUM('DOMICILIO','RECOGER') NOT NULL")
    private String tipoEntrega;

    @Column(name = "direccion", length = 150)
    private String direccion;

    @Column(name = "ciudad", length = 60)
    private String ciudad;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Column(name = "notas", length = 255)
    private String notas;

    @Column(name = "nombre_contacto", length = 100)
    private String nombreContacto;

    @Column(name = "email_contacto", length = 120)
    private String emailContacto;

    @Column(name = "estado", nullable = false, columnDefinition = "ENUM('RECIBIDO','PREPARANDO','ENVIADO','ENTREGADO','CANCELADO') NOT NULL DEFAULT 'RECIBIDO'")
    private String estado;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "fecha_actualizacion", insertable = false, updatable = false, columnDefinition = "DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP")
    private LocalDateTime fechaActualizacion;

    @OneToMany(mappedBy = "pedido")
    private List<PedidoHistorial> historial = new ArrayList<>();

    @OneToMany(mappedBy = "pedido")
    private List<Devolucion> devoluciones = new ArrayList<>();

    public Integer getIdPedido() { return idPedido; }
    public void setIdPedido(Integer idPedido) { this.idPedido = idPedido; }

    public Venta getVenta() { return venta; }
    public void setVenta(Venta venta) { this.venta = venta; }

    public String getCodigoSeguimiento() { return codigoSeguimiento; }
    public void setCodigoSeguimiento(String codigoSeguimiento) { this.codigoSeguimiento = codigoSeguimiento; }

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

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(LocalDateTime fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }

    public List<PedidoHistorial> getHistorial() { return historial; }
    public void setHistorial(List<PedidoHistorial> historial) { this.historial = historial; }

    public List<Devolucion> getDevoluciones() { return devoluciones; }
    public void setDevoluciones(List<Devolucion> devoluciones) { this.devoluciones = devoluciones; }
}
