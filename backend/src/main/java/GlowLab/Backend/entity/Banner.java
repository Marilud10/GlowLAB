package GlowLab.Backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

/**
 * Banner de bienvenida de la página de inicio (una sola fila, id 1).
 * Tabla: banner_inicio
 */
@Entity
@Table(name = "banner_inicio")
public class Banner {

    @Id
    @Column(name = "id_banner", nullable = false)
    private Integer idBanner;

    @Column(name = "etiqueta", length = 60)
    private String etiqueta;

    @Column(name = "titulo", nullable = false, length = 120)
    private String titulo;

    @Column(name = "subtitulo", length = 255)
    private String subtitulo;

    @Column(name = "texto_boton", length = 40)
    private String textoBoton;

    @Column(name = "enlace_boton", length = 255)
    private String enlaceBoton;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    @Column(name = "activo", nullable = false)
    private boolean activo;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "fecha_actualizacion", insertable = false, updatable = false, columnDefinition = "DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP")
    private LocalDateTime fechaActualizacion;

    public Integer getIdBanner() { return idBanner; }
    public void setIdBanner(Integer idBanner) { this.idBanner = idBanner; }

    public String getEtiqueta() { return etiqueta; }
    public void setEtiqueta(String etiqueta) { this.etiqueta = etiqueta; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getSubtitulo() { return subtitulo; }
    public void setSubtitulo(String subtitulo) { this.subtitulo = subtitulo; }

    public String getTextoBoton() { return textoBoton; }
    public void setTextoBoton(String textoBoton) { this.textoBoton = textoBoton; }

    public String getEnlaceBoton() { return enlaceBoton; }
    public void setEnlaceBoton(String enlaceBoton) { this.enlaceBoton = enlaceBoton; }

    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(LocalDateTime fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }
}
