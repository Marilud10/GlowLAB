package GlowLab.Backend.controller;

import GlowLab.Backend.service.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import jakarta.validation.Valid;
import GlowLab.Backend.dto.ClienteDTO;
import GlowLab.Backend.service.AdministradorService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Sesión del administrador y estadísticas del panel. */
@RestController
@RequestMapping("/api/admin")
public class AdministradorController {

    private final AdministradorService adminService;
    private final AuthService authService;

    public AdministradorController(AdministradorService adminService, AuthService authService) {
        this.adminService = adminService;
        this.authService = authService;
    }

    @PutMapping("/password")
    public Map<String, Object> cambiarPassword(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody ClienteDTO.CambioPassword req) {
        adminService.cambiarPassword(jwt.getSubject(), req.actual(), req.nueva());
        // El token anterior deja de valer al cambiar la contraseña: se entrega uno nuevo
        return Map.of("ok", true, "mensaje", "Contraseña actualizada", "token", authService.tokenTrasCambioAdmin(jwt.getSubject()));
    }

    @GetMapping("/resumen")
    public Map<String, Object> resumen() {
        return adminService.resumenAdmin();
    }
}
