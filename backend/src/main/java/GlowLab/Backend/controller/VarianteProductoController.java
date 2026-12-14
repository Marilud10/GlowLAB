package GlowLab.Backend.controller;

import org.springframework.validation.annotation.Validated;
import jakarta.validation.groups.Default;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import GlowLab.Backend.dto.VarianteProductoDTO;
import GlowLab.Backend.service.VarianteProductoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Inventario y tonos (variantes) del panel del admin. */
@RestController
@RequestMapping("/api/admin")
public class VarianteProductoController {

    /** Cantidad a reponer en el inventario. */
    public record Reposicion(@Positive(message = "La cantidad a reponer debe ser mayor que 0.") int cantidad) { }

    private final VarianteProductoService varianteService;

    public VarianteProductoController(VarianteProductoService varianteService) {
        this.varianteService = varianteService;
    }

    @GetMapping("/inventario")
    public List<VarianteProductoDTO> inventario() {
        return varianteService.inventario();
    }

    @PostMapping("/variantes")
    public ResponseEntity<VarianteProductoDTO> crearVariante(@Validated({Default.class, VarianteProductoDTO.AlCrear.class}) @RequestBody VarianteProductoDTO.Datos datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(varianteService.crearVariante(datos));
    }

    @PutMapping("/variantes/{id}")
    public VarianteProductoDTO actualizarVariante(@PathVariable int id, @Valid @RequestBody VarianteProductoDTO.Datos datos) {
        return varianteService.actualizarVariante(id, datos);
    }

    @PutMapping("/variantes/{id}/reponer")
    public VarianteProductoDTO reponer(@PathVariable int id, @Valid @RequestBody Reposicion req) {
        return varianteService.reponerStock(id, req.cantidad());
    }

    @DeleteMapping("/variantes/{id}")
    public Map<String, Object> eliminarVariante(@PathVariable int id) {
        return Map.of("ok", true, "mensaje", varianteService.eliminarVariante(id));
    }
}
