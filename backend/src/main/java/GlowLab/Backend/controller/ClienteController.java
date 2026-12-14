package GlowLab.Backend.controller;

import GlowLab.Backend.service.AuthService;
import GlowLab.Backend.security.JwtService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import jakarta.validation.Valid;
import GlowLab.Backend.dto.ClienteDTO;
import GlowLab.Backend.service.ClienteService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Cuenta de la clienta con sesión (perfil, avatar, contraseña, alertas) y clientes del panel del admin.
 * El registro y el login están en AuthController.
 * Las rutas /api/clientes/yo/** están protegidas: el interceptor deja el id del cliente en la petición.
 */
@RestController
@RequestMapping("/api")
public class ClienteController {

    /** Activar o desactivar las alertas por correo. */
    public record Alertas(boolean alertasCorreo) { }

    private final ClienteService clienteService;
    private final AuthService authService;

    public ClienteController(ClienteService clienteService, AuthService authService) {
        this.clienteService = clienteService;
        this.authService = authService;
    }

    /** Id de la clienta del token (la ruta /api/clientes/yo/** ya exige un JWT de tipo CLIENTE). */
    static int idCliente(Jwt jwt) {
        return JwtService.idCliente(jwt);
    }

    @GetMapping("/clientes/yo")
    public ClienteDTO yo(@AuthenticationPrincipal Jwt jwt) {
        return clienteService.clientePorId(idCliente(jwt));
    }

    @PutMapping("/clientes/yo/perfil")
    public ClienteDTO actualizarPerfil(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ClienteDTO.Perfil datos) {
        return clienteService.actualizarPerfil(idCliente(jwt), datos);
    }

    @PostMapping("/clientes/yo/avatar")
    public ClienteDTO subirAvatar(@AuthenticationPrincipal Jwt jwt, @RequestParam("imagen") MultipartFile imagen) {
        return clienteService.subirAvatar(idCliente(jwt), imagen);
    }

    @PutMapping("/clientes/yo/password")
    public Map<String, Object> cambiarPassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ClienteDTO.CambioPassword datos) {
        clienteService.cambiarPasswordCliente(idCliente(jwt), datos.actual(), datos.nueva());
        // El token anterior deja de valer al cambiar la contraseña: se entrega uno nuevo
        return Map.of("ok", true, "mensaje", "Contraseña actualizada", "token", authService.tokenTrasCambioCliente(jwt.getSubject()));
    }

    @PutMapping("/clientes/yo/alertas")
    public ClienteDTO alertas(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Alertas datos) {
        return clienteService.cambiarAlertas(idCliente(jwt), datos.alertasCorreo());
    }

    // ---- Clientes (admin)
    @GetMapping("/admin/clientes")
    public List<ClienteDTO> clientes() {
        return clienteService.listarClientes();
    }

    @PutMapping("/admin/clientes/{id}")
    public ClienteDTO actualizarCliente(@PathVariable int id, @Valid @RequestBody ClienteDTO.DatosAdmin datos) {
        return clienteService.actualizarCliente(id, datos);
    }

    @DeleteMapping("/admin/clientes/{id}")
    public Map<String, Object> eliminarCliente(@PathVariable int id) {
        return Map.of("ok", true, "mensaje", clienteService.eliminarCliente(id));
    }
}
