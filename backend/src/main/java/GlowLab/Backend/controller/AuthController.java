package GlowLab.Backend.controller;

import GlowLab.Backend.dto.ClienteDTO;
import GlowLab.Backend.dto.LoginRequest;
import GlowLab.Backend.dto.TokenResponse;
import GlowLab.Backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoints públicos de autenticación: emiten el JWT (TokenResponse) que luego se envía como
 * {@code Authorization: Bearer <token>}. No hay refresh tokens ni sesiones en el servidor.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Autenticación", description = "Login, registro y cierre de sesión (JWT HS256)")
public class AuthController {

    /**
     * Crear contraseña la primera vez (clientes de antes de las contraseñas).
     *
     * @param codigo   obligatorio: código único GLOW-1042 (si existe lo decide el service: 404)
     * @param password obligatoria, 8 a 72 caracteres, con letras y números (formato: 400)
     */
    public record PrimeraClave(
            @NotBlank(message = "Ingresa tu código único (ej. GLOW-1042).") String codigo,
            @NotNull(message = "La contraseña debe tener al menos 8 caracteres.")
            @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres.")
            @Size(max = 72, message = "La contraseña es demasiado larga (máx. 72).")
            @Pattern(regexp = ClienteDTO.PATRON_PASSWORD, message = "La contraseña debe tener letras y números.") String password) {
        @Override public String toString() { return "PrimeraClave[codigo=" + codigo + ", password=****]"; }
    }

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Login del administrador", description = "Devuelve un JWT con scope ADMIN (vence en 8 h). 401 si las credenciales no coinciden.")
    @PostMapping("/admin/login")
    public TokenResponse loginAdmin(@Valid @RequestBody LoginRequest req) {
        return authService.loginAdmin(req);
    }

    @Operation(summary = "Login de la clienta", description = "Con código único o correo. Devuelve un JWT con scope CLIENTE (vence en 7 días). "
            + "401 si las credenciales no coinciden; 409 (requiere-crear-password) si la cuenta aún no tiene contraseña.")
    @PostMapping("/clientes/login")
    public TokenResponse loginCliente(@Valid @RequestBody LoginRequest req) {
        return authService.loginCliente(req);
    }

    @Operation(summary = "Registro de clienta", description = "Crea la cuenta y devuelve el JWT para entrar directo.")
    @PostMapping("/clientes")
    public ResponseEntity<TokenResponse> registrar(@Valid @RequestBody ClienteDTO.Registro datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(datos));
    }

    @Operation(summary = "Primera contraseña", description = "Para cuentas antiguas sin contraseña. Devuelve el JWT.")
    @PostMapping("/clientes/primera-clave")
    public TokenResponse primeraClave(@Valid @RequestBody PrimeraClave req) {
        return authService.crearPrimeraPassword(req.codigo(), req.password());
    }

    @Operation(summary = "Cerrar sesión (admin)", description = "Sin estado: el servidor no guarda sesiones; el frontend descarta el token.")
    @PostMapping("/admin/logout")
    public Map<String, Object> logoutAdmin() {
        return Map.of("ok", true, "mensaje", "Sesión cerrada");
    }

    @Operation(summary = "Cerrar sesión (clienta)", description = "Sin estado: el servidor no guarda sesiones; el frontend descarta el token.")
    @PostMapping("/clientes/logout")
    public Map<String, Object> logoutCliente() {
        return Map.of("ok", true, "mensaje", "Sesión cerrada");
    }
}
