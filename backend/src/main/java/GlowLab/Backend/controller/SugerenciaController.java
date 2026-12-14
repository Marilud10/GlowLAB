package GlowLab.Backend.controller;

import GlowLab.Backend.security.JwtService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import jakarta.validation.Valid;
import GlowLab.Backend.dto.SugerenciaDTO;
import GlowLab.Backend.service.ClienteService;
import GlowLab.Backend.service.SugerenciaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Buzón de sugerencias. */
@RestController
@RequestMapping("/api")
public class SugerenciaController {

    private final SugerenciaService sugerenciaService;
    private final ClienteService clienteService;

    public SugerenciaController(SugerenciaService sugerenciaService, ClienteService clienteService) {
        this.sugerenciaService = sugerenciaService;
        this.clienteService = clienteService;
    }

    /** Cualquiera puede escribir; con sesión queda asociado a su cuenta. */
    @PostMapping("/sugerencias")
    public Map<String, Object> enviar(@AuthenticationPrincipal Jwt jwt,
                                      @Valid @RequestBody SugerenciaDTO.Datos datos) {
        sugerenciaService.enviarSugerencia(JwtService.idCliente(jwt), datos);
        return Map.of("ok", true, "mensaje", "¡Gracias! Recibimos tu mensaje.");
    }

    @GetMapping("/clientes/yo/sugerencias")
    public List<SugerenciaDTO> misSugerencias(@AuthenticationPrincipal Jwt jwt) {
        return sugerenciaService.sugerenciasDeCliente(ClienteController.idCliente(jwt));
    }

    @GetMapping("/admin/sugerencias")
    public List<SugerenciaDTO> sugerencias(@RequestParam(defaultValue = "NUEVA") String estado) {
        return sugerenciaService.sugerenciasAdmin(estado);
    }

    @PutMapping("/admin/sugerencias/{id}")
    public SugerenciaDTO responder(@PathVariable int id, @Valid @RequestBody SugerenciaDTO.Respuesta datos) {
        return sugerenciaService.responderSugerencia(id, datos);
    }
}
