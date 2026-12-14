package GlowLab.Backend.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import GlowLab.Backend.util.CorreoUtil;
import java.time.LocalDateTime;

/**
 * Mensaje del buzón de sugerencias, felicitaciones y quejas.
 * <p>
 * <b>Salida</b> de GET /api/clientes/yo/sugerencias y de GET /api/admin/sugerencias. No se valida: lo arma el servidor a partir de la base de datos.
 * Los records {@link Datos} (enviar) y {@link Respuesta} (admin) son las <b>entradas</b>.
 */
public class SugerenciaDTO {

    /** Identificador del mensaje. Ejemplo: {@code 9}. */
    private int idSugerencia;
    /** Clienta que lo envió; null si lo envió alguien sin cuenta. Ejemplo: {@code 11}. */
    private Integer idCliente;
    /** Nombre de quien escribe. Ejemplo: {@code "Laura"}. */
    private String nombre;
    /** Correo para responder (opcional). Ejemplo: {@code "laura@correo.com"}. */
    private String email;
    /** SUGERENCIA, FELICITACION, QUEJA o IDEA_PRODUCTO. */
    private String tipo;
    /** Texto del mensaje. Ejemplo: {@code "¿Podrían traer más tonos de rubor?"}. */
    private String mensaje;
    /** Calificación de 1 a 5 (opcional). Ejemplo: {@code 5}. */
    private Integer calificacion;
    /** NUEVA, EN_REVISION, RESPONDIDA o ARCHIVADA. */
    private String estado;
    /** Respuesta del admin (opcional). Ejemplo: {@code "¡Gracias! Llegan en enero."}. */
    private String respuesta;
    /** Fecha y hora del envío. Ejemplo: {@code "2026-12-09T11:00:00"}. */
    private LocalDateTime fecha;
    /** Fecha y hora de la respuesta (null si no se ha respondido). */
    private LocalDateTime fechaRespuesta;

    public SugerenciaDTO() {
    }

    public int getIdSugerencia() { return idSugerencia; }
    public void setIdSugerencia(int idSugerencia) { this.idSugerencia = idSugerencia; }
    public Integer getIdCliente() { return idCliente; }
    public void setIdCliente(Integer idCliente) { this.idCliente = idCliente; }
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

    // ---- Datos que llegan o salen con este recurso
    // Las anotaciones de Jakarta Validation solo revisan FORMATO/ENTRADA (obligatorio, longitud, patrón, rango).
    // Si fallan, el controller ni siquiera llama al service y se responde 400 Bad Request con un
    // ValidationProblemDetail (errors: campo -> mensajes). Las REGLAS DE NEGOCIO (existencia, duplicados,
    // estados, stock, plazos) se validan en el service y responden 404 / 409 / 422.

    /**
     * <b>Entrada</b> para enviar un mensaje al buzón (POST /api/sugerencias). Es pública: con Bearer de CLIENTE
     * queda asociado a su cuenta.
     *
     * @param tipo         Tipo (opcional; si no llega es SUGERENCIA). Debe ser uno de los tipos disponibles. Ejemplo: {@code "IDEA_PRODUCTO"}.
     * @param mensaje      Mensaje. Obligatorio, máx. 1000 caracteres. Ejemplo: {@code "¿Podrían traer más tonos de rubor?"}.
     * @param calificacion De 1 a 5 (opcional; fuera de ese rango se ignora). Ejemplo: {@code 5}.
     * @param nombre       Nombre (opcional, solo sin sesión). Ejemplo: {@code "Laura"}.
     * @param email        Correo (opcional). Si llega, debe tener formato de correo. Ejemplo: {@code "laura@correo.com"}.
     */
    public record Datos(
            String tipo,
            @NotBlank(message = "Escribe tu mensaje.")
            @Size(max = 1000, message = "El mensaje puede tener máximo 1000 caracteres.") String mensaje,
            Integer calificacion,
            String nombre,
            @Email(regexp = CorreoUtil.PATRON_CORREO, message = "El correo no es válido.") String email) { }

    /**
     * <b>Entrada</b> con la que el admin responde o cambia el estado de un mensaje (PUT /api/admin/sugerencias/{id}).
     *
     * @param estado    Nuevo estado. Obligatorio: NUEVA, EN_REVISION, RESPONDIDA o ARCHIVADA. Ejemplo: {@code "RESPONDIDA"}.
     * @param respuesta Respuesta (opcional; obligatoria con RESPONDIDA). Ejemplo: {@code "¡Gracias! Llegan en enero."}.
     */
    public record Respuesta(
            @NotBlank(message = "Estado no válido.") String estado,
            String respuesta) { }
}
