package GlowLab.Backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * <b>Salida</b> de los endpoints que inician sesión: login del admin, login de la clienta, registro de una
 * cuenta nueva y creación de la primera contraseña. Trae el JWT que se envía después en cada petición
 * protegida como {@code Authorization: Bearer <accessToken>}. No incluye refresh token: al vencer
 * ({@code expiresAt}) se inicia sesión de nuevo.
 * <p>
 * Los campos que no aplican al tipo de cuenta no se envían ({@code null} se omite del JSON).
 *
 * @param accessToken JWT firmado con HS256 ({@code header.payload.firma}). Ejemplo: {@code "eyJhbGciOiJIUzI1NiIs..."}.
 * @param tokenType   Siempre {@code "Bearer"}: indica cómo enviarlo en el encabezado Authorization.
 * @param expiresIn   Segundos de vida del token desde que se emitió. Ejemplo: {@code 28800} (8 horas, admin)
 *                    o {@code 604800} (7 días, clienta).
 * @param expiresAt   Fecha y hora exacta en que vence (claim {@code exp}), en UTC. Ejemplo: {@code "2026-12-10T05:00:00Z"}.
 * @param tipoCuenta  {@code "ADMIN"} o {@code "CLIENTE"} (claim {@code scope}).
 * @param usuario     Solo admin: su nombre de usuario. Ejemplo: {@code "admin"}.
 * @param nombre      Nombre para saludar en pantalla. Ejemplo: {@code "Administradora GlowLab"}.
 * @param cliente     Solo clienta: los datos de su cuenta (código, nivel, puntos…). Ver {@link ClienteDTO}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Token JWT emitido al iniciar sesión.")
public record TokenResponse(
        @Schema(example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJhZG1pbiJ9.firma") String accessToken,
        @Schema(example = "Bearer") String tokenType,
        @Schema(example = "28800") long expiresIn,
        @Schema(example = "2026-12-10T05:00:00Z") Instant expiresAt,
        @Schema(example = "ADMIN", allowableValues = {"ADMIN", "CLIENTE"}) String tipoCuenta,
        @Schema(example = "admin") String usuario,
        @Schema(example = "Administradora GlowLab") String nombre,
        ClienteDTO cliente) {
}
