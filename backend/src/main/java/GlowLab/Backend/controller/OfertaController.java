package GlowLab.Backend.controller;

import jakarta.validation.Valid;
import GlowLab.Backend.dto.OfertaDTO;
import GlowLab.Backend.service.OfertaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Ofertas: activas (público, panel de notificaciones) y gestión del admin. */
@RestController
@RequestMapping("/api")
public class OfertaController {

    private final OfertaService ofertaService;

    public OfertaController(OfertaService ofertaService) {
        this.ofertaService = ofertaService;
    }

    @GetMapping("/ofertas")
    public List<OfertaDTO> activas() {
        return ofertaService.ofertas(true);
    }

    @GetMapping("/admin/ofertas")
    public List<OfertaDTO> todas() {
        return ofertaService.ofertas(false);
    }

    @PostMapping("/admin/ofertas")
    public Map<String, Object> crear(@Valid @RequestBody OfertaDTO.Datos datos) {
        ofertaService.crearOferta(datos);
        return Map.of("ok", true, "mensaje", "Oferta publicada");
    }

    @PutMapping("/admin/ofertas/{id}")
    public Map<String, Object> actualizar(@PathVariable int id, @Valid @RequestBody OfertaDTO.Datos datos) {
        ofertaService.actualizarOferta(id, datos);
        return Map.of("ok", true, "mensaje", "Oferta actualizada");
    }

    @DeleteMapping("/admin/ofertas/{id}")
    public Map<String, Object> eliminar(@PathVariable int id) {
        ofertaService.eliminarOferta(id);
        return Map.of("ok", true, "mensaje", "Oferta eliminada");
    }
}
