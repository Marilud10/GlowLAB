package GlowLab.Backend.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

/**
 * Oferta o anuncio que se muestra en la campana de notificaciones de la tienda.
 * <p>
 * <b>Salida</b> de GET /api/ofertas (solo activas) y de GET /api/admin/ofertas. No se valida: lo arma el servidor a partir de la base de datos.
 * El record {@link Datos} es la <b>entrada</b> para crear o editar una oferta.
 */
public class OfertaDTO {

    /** Identificador de la oferta. Ejemplo: {@code 3}. */
    private int idOferta;
    /** Título corto. Ejemplo: {@code "2x1 en labiales"}. */
    private String titulo;
    /** Texto de la oferta. Ejemplo: {@code "Solo este fin de semana en toda la línea Velvet."}. */
    private String mensaje;
    /** A dónde lleva al tocarla (opcional). Ejemplo: {@code "catalogo.html?categoria=Labios"}. */
    private String enlace;
    /** true si se muestra en la tienda. */
    private boolean activa;
    /** Fecha y hora en que se creó. Ejemplo: {@code "2026-12-01T09:00:00"}. */
    private LocalDateTime fechaCreacion;

    public OfertaDTO() {
    }

    public int getIdOferta() { return idOferta; }
    public void setIdOferta(int idOferta) { this.idOferta = idOferta; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public String getEnlace() { return enlace; }
    public void setEnlace(String enlace) { this.enlace = enlace; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    // ---- Datos que llegan o salen con este recurso
    // Las anotaciones de Jakarta Validation solo revisan FORMATO/ENTRADA (obligatorio, longitud, patrón, rango).
    // Si fallan, el controller ni siquiera llama al service y se responde 400 Bad Request con un
    // ValidationProblemDetail (errors: campo -> mensajes). Las REGLAS DE NEGOCIO (existencia, duplicados,
    // estados, stock, plazos) se validan en el service y responden 404 / 409 / 422.

    /**
     * <b>Entrada</b> para crear (POST /api/admin/ofertas) o editar (PUT /api/admin/ofertas/{id}) una oferta.
     * Requiere Bearer de ADMIN.
     *
     * @param titulo  Título. Obligatorio, máx. 100 caracteres. Ejemplo: {@code "2x1 en labiales"}.
     * @param mensaje Mensaje. Obligatorio, máx. 255 caracteres. Ejemplo: {@code "Solo este fin de semana."}.
     * @param enlace  Enlace (opcional, se recorta a 255). Ejemplo: {@code "catalogo.html?categoria=Labios"}.
     * @param activa  Si queda visible (opcional; si no llega, queda activa). Ejemplo: {@code true}.
     */
    public record Datos(
            @NotBlank(message = "La oferta necesita título y mensaje.")
            @Size(max = 100, message = "Título máx. 100 caracteres y mensaje máx. 255.") String titulo,
            @NotBlank(message = "La oferta necesita título y mensaje.")
            @Size(max = 255, message = "Título máx. 100 caracteres y mensaje máx. 255.") String mensaje,
            String enlace,
            Boolean activa) { }
}
