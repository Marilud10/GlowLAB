package GlowLab.Backend.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import GlowLab.Backend.util.CorreoUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Cuenta de una clienta de GlowLab.
 * <p>
 * <b>Salida</b> de GET /api/clientes/yo, del perfil, del login/registro (dentro de {@link TokenResponse})
 * y del listado de clientes del admin (GET /api/admin/clientes). No se valida: lo arma el servidor a partir de la base de datos.
 * Nunca incluye la contraseña ni su hash.
 * <p>
 * Los records anidados son los datos de <b>entrada</b> de cada operación de la cuenta; sus anotaciones
 * revisan solo el formato (400 Bad Request). Las reglas de negocio (correo repetido, contraseña actual
 * incorrecta…) las aplica ClienteService.
 */
public class ClienteDTO {

    public static final int PUNTOS_PLATA = 100;
    public static final int PUNTOS_ORO = 300;

    /** Identificador interno de la clienta. Ejemplo: {@code 42}. */
    private int idCliente;
    /** Código con el que la clienta inicia sesión y se identifica en la tienda. Ejemplo: {@code "GLOW-1042"}. */
    private String codigoUnico;
    /** Nombre completo. Ejemplo: {@code "Laura Gómez"}. */
    private String nombre;
    /** Celular u otro dato de contacto (opcional). Ejemplo: {@code "300 123 4567"}. */
    private String contacto;
    /** Puntos acumulados por sus compras (1 punto por cada $1.000). Ejemplo: {@code 135}. */
    private int puntos;
    /** Nivel del GlowClub según los puntos: {@code BRONCE} (0-99), {@code PLATA} (100-299) u {@code ORO} (300 o más). */
    private String nivel;
    /** Fecha y hora en que creó la cuenta. Ejemplo: {@code "2026-11-02T10:15:00"}. */
    private LocalDateTime fechaRegistro;
    /**
     * Foto o ícono de perfil: un ícono {@code "preset:girasol"} o una imagen subida {@code "/uploads/a1b2.png"}; null si no tiene.
     */
    private String avatarUrl;
    /** Correo para alertas y confirmaciones (opcional). Ejemplo: {@code "laura@correo.com"}. */
    private String email;
    /** true si quiere recibir por correo las alertas de productos exclusivos a punto de agotarse. */
    private boolean alertasCorreo;
    /** true si la cuenta ya tiene contraseña (las cuentas antiguas pueden no tenerla). Nunca se expone el hash. */
    private boolean tienePassword;
    /** Número de compras de la clienta. Solo se llena en el listado del admin. Ejemplo: {@code 3}. */
    private int cantidadCompras;

    public ClienteDTO() {
    }

    public ClienteDTO(int idCliente, String codigoUnico, String nombre, String contacto,
                   int puntos, String nivel, LocalDateTime fechaRegistro) {
        this.idCliente = idCliente;
        this.codigoUnico = codigoUnico;
        this.nombre = nombre;
        this.contacto = contacto;
        this.puntos = puntos;
        this.nivel = nivel;
        this.fechaRegistro = fechaRegistro;
    }

    /** Descuento de su nivel en cada compra: {@code 0} (BRONCE), {@code 0.05} (PLATA) o {@code 0.10} (ORO). */
    public BigDecimal getPorcentajeDescuento() {
        if ("ORO".equals(nivel)) return new BigDecimal("0.10");
        if ("PLATA".equals(nivel)) return new BigDecimal("0.05");
        return BigDecimal.ZERO;
    }

    /** Nivel que alcanzará después: {@code "PLATA"} u {@code "ORO"}; null si ya es ORO. */
    public String getSiguienteNivel() {
        if ("ORO".equals(nivel)) return null;
        return "PLATA".equals(nivel) ? "ORO" : "PLATA";
    }

    /** Puntos que le faltan para el siguiente nivel. Ejemplo: {@code 65}. */
    public int getPuntosFaltantes() {
        if ("ORO".equals(nivel)) return 0;
        int meta = "PLATA".equals(nivel) ? PUNTOS_ORO : PUNTOS_PLATA;
        return Math.max(0, meta - puntos);
    }

    /** Avance hacia el siguiente nivel, de 0 a 100 (para la barra de progreso). Ejemplo: {@code 35}. */
    public int getProgresoNivel() {
        if ("ORO".equals(nivel)) return 100;
        int inicio = "PLATA".equals(nivel) ? PUNTOS_PLATA : 0;
        int meta = "PLATA".equals(nivel) ? PUNTOS_ORO : PUNTOS_PLATA;
        int progreso = (int) Math.round((puntos - inicio) * 100.0 / (meta - inicio));
        return Math.max(0, Math.min(100, progreso));
    }

    public int getIdCliente() { return idCliente; }
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }
    public String getCodigoUnico() { return codigoUnico; }
    public void setCodigoUnico(String codigoUnico) { this.codigoUnico = codigoUnico; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getContacto() { return contacto; }
    public void setContacto(String contacto) { this.contacto = contacto; }
    public int getPuntos() { return puntos; }
    public void setPuntos(int puntos) { this.puntos = puntos; }
    public String getNivel() { return nivel; }
    public void setNivel(String nivel) { this.nivel = nivel; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public boolean isAlertasCorreo() { return alertasCorreo; }
    public void setAlertasCorreo(boolean alertasCorreo) { this.alertasCorreo = alertasCorreo; }
    public boolean isTienePassword() { return tienePassword; }
    public void setTienePassword(boolean tienePassword) { this.tienePassword = tienePassword; }
    public int getCantidadCompras() { return cantidadCompras; }
    public void setCantidadCompras(int cantidadCompras) { this.cantidadCompras = cantidadCompras; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    // ---- Datos que llegan o salen con este recurso
    // Las anotaciones de Jakarta Validation solo revisan FORMATO/ENTRADA (obligatorio, longitud, patrón, rango).
    // Si fallan, el controller ni siquiera llama al service y se responde 400 Bad Request con un
    // ValidationProblemDetail (errors: campo -> mensajes). Las REGLAS DE NEGOCIO (existencia, duplicados,
    // estados, stock, plazos) se validan en el service y responden 404 / 409 / 422.

    /** Contraseña de clienta: 8 a 72 caracteres (72 es el límite de BCrypt) con letras y números. */
    public static final String PATRON_PASSWORD = "^(?=.*[A-Za-zÁÉÍÓÚáéíóúÑñ])(?=.*\\d).*$";

    /**
     * <b>Entrada</b> del registro de una cuenta nueva (POST /api/clientes). Devuelve un {@link TokenResponse}.
     *
     * @param nombre        Nombre completo. Obligatorio, máx. 100 caracteres. Ejemplo: {@code "Laura Gómez"}.
     * @param email         Correo (opcional). Si llega, debe tener formato de correo y máx. 120 caracteres.
     *                      Que no lo use otra cuenta se revisa en el service (409). Ejemplo: {@code "laura@correo.com"}.
     * @param contacto      Celular (opcional, se recorta a 100 caracteres). Ejemplo: {@code "300 123 4567"}.
     * @param password      Contraseña. Obligatoria, de 8 a 72 caracteres, con letras y números. Ejemplo: {@code "Girasol2026"}.
     * @param alertasCorreo Si quiere alertas por correo (opcional; si no llega, se activan cuando hay correo). Ejemplo: {@code true}.
     */
    public record Registro(
            @NotBlank(message = "El nombre es obligatorio para inscribirte.")
            @Size(max = 100, message = "El nombre no puede superar 100 caracteres.") String nombre,
            @Email(regexp = CorreoUtil.PATRON_CORREO, message = "Escribe un correo válido.")
            @Size(max = 120, message = "Escribe un correo válido.") String email,
            String contacto,
            @NotNull(message = "La contraseña debe tener al menos 8 caracteres.")
            @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres.")
            @Size(max = 72, message = "La contraseña es demasiado larga (máx. 72).")
            @Pattern(regexp = PATRON_PASSWORD, message = "La contraseña debe tener letras y números.") String password,
            Boolean alertasCorreo) { }

    /**
     * <b>Entrada</b> para editar el perfil de la clienta con sesión (PUT /api/clientes/yo/perfil, requiere Bearer).
     *
     * @param nombre    Nombre. Obligatorio, máx. 100 caracteres. Ejemplo: {@code "Laura Gómez"}.
     * @param contacto  Celular (opcional). Ejemplo: {@code "300 123 4567"}.
     * @param avatarUrl Ícono {@code "preset:<nombre>"} o imagen subida {@code "/uploads/..."} (opcional; que el ícono exista
     *                  lo revisa el service). Ejemplo: {@code "preset:girasol"}.
     * @param email     Correo (opcional). Formato de correo, máx. 120 caracteres. Ejemplo: {@code "laura@correo.com"}.
     */
    public record Perfil(
            @NotBlank(message = "El nombre es obligatorio.")
            @Size(max = 100, message = "El nombre no puede superar 100 caracteres.") String nombre,
            String contacto,
            String avatarUrl,
            @Email(regexp = CorreoUtil.PATRON_CORREO, message = "Escribe un correo válido.")
            @Size(max = 120, message = "Escribe un correo válido.") String email) { }

    /**
     * <b>Entrada</b> para cambiar la contraseña propia: PUT /api/clientes/yo/password y PUT /api/admin/password
     * (ambos requieren Bearer). La respuesta trae un token nuevo, porque el anterior deja de valer.
     *
     * @param actual Contraseña actual. Obligatoria (si coincide lo decide el service: 422). Ejemplo: {@code "Girasol2026"}.
     * @param nueva  Contraseña nueva. Obligatoria, de 8 a 72 caracteres. Para clientas además debe tener letras y números
     *               (lo revisa ClienteService). Ejemplo: {@code "Sol2027brillo"}.
     */
    public record CambioPassword(
            @NotBlank(message = "Escribe tu contraseña actual.") String actual,
            @NotNull(message = "La nueva contraseña debe tener al menos 8 caracteres.")
            @Size(min = 8, message = "La nueva contraseña debe tener al menos 8 caracteres.")
            @Size(max = 72, message = "La contraseña es demasiado larga (máx. 72).") String nueva) { }

    /**
     * <b>Entrada</b> con la que el admin edita una clienta (PUT /api/admin/clientes/{id}, requiere Bearer de ADMIN).
     *
     * @param nombre        Nombre. Obligatorio, máx. 100 caracteres. Ejemplo: {@code "Laura Gómez"}.
     * @param contacto      Celular (opcional). Ejemplo: {@code "300 123 4567"}.
     * @param puntos        Puntos. Obligatorio, 0 o más; el nivel se recalcula solo. Ejemplo: {@code 320}.
     * @param email         Correo (opcional). Formato de correo, máx. 120 caracteres. Ejemplo: {@code "laura@correo.com"}.
     * @param nuevaPassword Contraseña nueva si la clienta la olvidó (opcional; vacío = no se cambia). Si llega, debe tener
     *                      8 a 72 caracteres con letras y números, y cierra las sesiones abiertas de la clienta. Ejemplo: {@code "Temporal2026"}.
     */
    public record DatosAdmin(
            @NotBlank(message = "El nombre es obligatorio.")
            @Size(max = 100, message = "El nombre no puede superar 100 caracteres.") String nombre,
            String contacto,
            @NotNull(message = "Los puntos deben ser 0 o más.")
            @PositiveOrZero(message = "Los puntos deben ser 0 o más.") Integer puntos,
            @Email(regexp = CorreoUtil.PATRON_CORREO, message = "Escribe un correo válido.")
            @Size(max = 120, message = "Escribe un correo válido.") String email,
            String nuevaPassword) { }
}
