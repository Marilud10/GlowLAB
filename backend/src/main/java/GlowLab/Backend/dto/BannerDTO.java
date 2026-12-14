package GlowLab.Backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

/**
 * Banner principal de la página de inicio.
 * <p>
 * Es <b>salida</b> de GET /api/banner y <b>entrada</b> de PUT /api/admin/banner (requiere Bearer de ADMIN).
 * Al guardar, solo {@code titulo} es obligatorio (400 si llega vacío); los demás textos se recortan a su largo máximo.
 */
public class BannerDTO {

    /** Texto pequeño sobre el título (opcional). Ejemplo: {@code "Temporada Girasol"}. */
    private String etiqueta;
    /** Texto grande con efecto de luz. Obligatorio al guardar. Ejemplo: {@code "Brilla como un girasol"}. */
    @NotBlank(message = "El banner necesita un título.")
    private String titulo;
    /** Texto de apoyo (opcional). Ejemplo: {@code "Nueva colección de iluminadores"}. */
    private String subtitulo;
    /** Texto del botón (opcional). Ejemplo: {@code "Ver colección"}. */
    private String textoBoton;
    /** A dónde lleva el botón (opcional). Ejemplo: {@code "catalogo.html?categoria=Labios"}. */
    private String enlaceBoton;
    /**
     * Imagen del banner (opcional): subida {@code "/uploads/..."} o enlace https. Ejemplo: {@code "/uploads/banner.png"}.
     */
    private String imagenUrl;
    /** true si el banner se muestra. */
    private boolean activo;
    /** Última vez que se guardó (solo salida). Ejemplo: {@code "2026-12-05T18:30:00"}. */
    private LocalDateTime fechaActualizacion;

    public BannerDTO() {
    }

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
