package GlowLab.Backend.controller;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import GlowLab.Backend.dto.CorreoDTO;
import GlowLab.Backend.service.CorreoEnviadoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Correos enviados: los del cliente (sus beneficios) y el listado del admin. */
@RestController
@RequestMapping("/api")
public class CorreoEnviadoController {

    private final CorreoEnviadoService correoService;

    public CorreoEnviadoController(CorreoEnviadoService correoService) {
        this.correoService = correoService;
    }

    @GetMapping("/clientes/yo/correos")
    public List<CorreoDTO.DeCliente> misCorreos(@AuthenticationPrincipal Jwt jwt) {
        return correoService.correosDeCliente(ClienteController.idCliente(jwt));
    }

    @GetMapping("/admin/correos")
    public List<CorreoDTO.ParaAdmin> correos() {
        return correoService.correosRecientes();
    }
}
