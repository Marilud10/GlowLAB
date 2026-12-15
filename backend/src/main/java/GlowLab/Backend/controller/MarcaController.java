package GlowLab.Backend.controller;

import GlowLab.Backend.dto.MarcaDTO;
import GlowLab.Backend.service.MarcaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Marcas de los productos. Todo bajo /api/admin: requiere Bearer de ADMIN. */
@RestController
@RequestMapping("/api/admin/marcas")
public class MarcaController {

    private final MarcaService marcaService;

    public MarcaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    public List<MarcaDTO> marcas() {
        return marcaService.marcas();
    }

    @PostMapping
    public List<MarcaDTO> crearMarca(@Valid @RequestBody MarcaDTO.Datos datos) {
        return marcaService.crearMarca(datos);
    }

    @PutMapping("/{id}")
    public List<MarcaDTO> actualizarMarca(@PathVariable int id, @Valid @RequestBody MarcaDTO.Datos datos) {
        return marcaService.actualizarMarca(id, datos);
    }

    @DeleteMapping("/{id}")
    public List<MarcaDTO> eliminarMarca(@PathVariable int id) {
        return marcaService.eliminarMarca(id);
    }
}
