package GlowLab.Backend.controller;

import jakarta.validation.Valid;
import GlowLab.Backend.dto.CategoriaDTO;
import GlowLab.Backend.service.CategoriaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping("/categorias")
    public List<CategoriaDTO> categorias() {
        return categoriaService.categorias();
    }

    /** Vista previa del código que recibirá el próximo tono de la categoría. Ej.: ?categoria=Uñas → GL-UNA-01 */
    @GetMapping("/admin/categorias/siguiente-codigo")
    public CategoriaDTO.SiguienteCodigo siguienteCodigo(@RequestParam String categoria) {
        return categoriaService.siguienteCodigo(categoria);
    }

    @PostMapping("/admin/categorias")
    public List<CategoriaDTO> crearCategoria(@Valid @RequestBody CategoriaDTO.Datos datos) {
        return categoriaService.crearCategoria(datos);
    }

    @PutMapping("/admin/categorias/{id}")
    public List<CategoriaDTO> actualizarCategoria(@PathVariable int id, @Valid @RequestBody CategoriaDTO.Datos datos) {
        return categoriaService.actualizarCategoria(id, datos);
    }

    @DeleteMapping("/admin/categorias/{id}")
    public List<CategoriaDTO> eliminarCategoria(@PathVariable int id) {
        return categoriaService.eliminarCategoria(id);
    }
}
