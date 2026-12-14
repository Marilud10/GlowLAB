package GlowLab.Backend.controller;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import GlowLab.Backend.dto.DevolucionDTO;
import GlowLab.Backend.service.DevolucionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Devoluciones: solicitud del cliente y gestión del admin. */
@RestController
@RequestMapping("/api")
public class DevolucionController {

    private final DevolucionService devolucionService;

    public DevolucionController(DevolucionService devolucionService) {
        this.devolucionService = devolucionService;
    }

    /** Motivos de devolución, plazo y tipos de mensaje del buzón. */
    @GetMapping("/opciones-postventa")
    public Map<String, Object> opcionesPostventa() {
        return devolucionService.opcionesDevolucion();
    }

    @GetMapping("/clientes/yo/devoluciones")
    public List<DevolucionDTO> misDevoluciones(@AuthenticationPrincipal Jwt jwt) {
        return devolucionService.devolucionesDeCliente(ClienteController.idCliente(jwt));
    }

    @PostMapping("/clientes/yo/devoluciones")
    public ResponseEntity<DevolucionDTO> pedirDevolucion(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DevolucionDTO.Solicitud datos) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(devolucionService.solicitarDevolucion(ClienteController.idCliente(jwt), datos));
    }

    @GetMapping("/admin/devoluciones")
    public List<DevolucionDTO> devoluciones(@RequestParam(defaultValue = "SOLICITADA") String estado) {
        return devolucionService.devolucionesAdmin(estado);
    }

    @PutMapping("/admin/devoluciones/{id}")
    public DevolucionDTO responder(@PathVariable int id, @Valid @RequestBody DevolucionDTO.Respuesta datos) {
        return devolucionService.responderDevolucion(id, datos);
    }
}
