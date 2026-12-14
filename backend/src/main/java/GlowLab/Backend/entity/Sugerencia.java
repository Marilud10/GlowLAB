package GlowLab.Backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.Generated;

/**
 * Mensaje del buzón de sugerencias. NUEVA -> EN_REVISION -> RESPONDIDA | ARCHIVADA
 * Tabla: sugerencias
 */
@Entity
@Table(name = "sugerencias")
public class Sugerencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sugerencia", nullable = false)
    private Integer idSugerencia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @Column(name = "nombre", length = 100)
    private String nombre;

    @Column(name = "email", length = 120)
    private String email;

    @Column(name = "tipo", nullable = false, length = 20)
    private String tipo;

    @Column(name = "mensaje", nullable = false, length = 1000)
    private String mensaje;

    @Column(name = "calificacion")
    private Integer calificacion;

    @Column(name = "estado", nullable = false, columnDefinition = "ENUM('NUEVA','EN_REVISION','RESPONDIDA','ARCHIVADA') NOT NULL DEFAULT 'NUEVA'")
    private String estado;

    @Column(name = "respuesta", length = 1000)
    private String respuesta;

    @Generated
    @Column(name = "fecha", insertable = false, updatable = false, columnDefinition = "DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime fecha;

    @Column(name = "fecha_respuesta")
    private LocalDateTime fechaRespuesta;

    public Integer getIdSugerencia() { return idSugerencia; }
    public void setIdSugerencia(Integer idSugerencia) { this.idSugerencia = idSugerencia; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public Integer getCalificacion() { return calificacion; }
    public void setCalificacion(Integer calificacion) { this.calificacion = calificacion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public LocalDateTime getFechaRespuesta() { return fechaRespuesta; }
    public void setFechaRespuesta(LocalDateTime fechaRespuesta) { this.fechaRespuesta = fechaRespuesta; }
}
