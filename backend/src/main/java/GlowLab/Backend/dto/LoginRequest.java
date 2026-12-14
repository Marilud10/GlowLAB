package GlowLab.Backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * <b>Entrada</b> del inicio de sesión. Se usa en los dos logins públicos:
 * {@code POST /api/admin/login} (administrador) y {@code POST /api/clientes/login} (clienta).
 * <p>
 * Las anotaciones solo revisan el formato (400 si falta un campo). Si el usuario existe y la contraseña
 * coincide lo decide AuthService; si no, responde 401 con un mensaje que no dice cuál de los dos falló.
 *
 * @param usuario  Quién inicia sesión. En el admin es su nombre de usuario; en la clienta, su código único
 *                 o su correo. Obligatorio, máx. 120 caracteres. Ejemplos: {@code "admin"}, {@code "GLOW-1042"},
 *                 {@code "laura@correo.com"}.
 * @param password Contraseña en texto plano: solo viaja en esta petición (usa HTTPS en producción) y se compara
 *                 con el hash BCrypt guardado; nunca se guarda ni se devuelve. Obligatoria, máx. 72 caracteres.
 *                 Ejemplo: {@code "Girasol2026"}.
 */
@Schema(description = "Credenciales para iniciar sesión (admin o clienta).")
public record LoginRequest(
        @Schema(description = "Usuario del admin, o código único / correo de la clienta", example = "GLOW-1042")
        @NotBlank(message = "Escribe tu usuario, código o correo.")
        @Size(max = 120, message = "El usuario no puede superar 120 caracteres.") String usuario,

        @Schema(description = "Contraseña", example = "Girasol2026")
        @NotBlank(message = "Escribe tu contraseña.")
        @Size(max = 72, message = "La contraseña es demasiado larga (máx. 72).") String password) {

    /** Evita que la contraseña aparezca en logs si alguien imprime el objeto. */
    @Override
    public String toString() {
        return "LoginRequest[usuario=" + usuario + ", password=****]";
    }
}
