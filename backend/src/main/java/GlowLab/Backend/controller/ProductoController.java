package GlowLab.Backend.controller;

import jakarta.validation.Valid;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.dto.VarianteProductoDTO;
import GlowLab.Backend.service.ProductoService;
import GlowLab.Backend.service.VarianteProductoService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Catálogo público y gestión de productos del admin (ocultar, eliminar, imágenes e importación). */
@RestController
@RequestMapping("/api")
public class ProductoController {

    /** Mostrar u ocultar un producto en la tienda. */
    public record Visibilidad(boolean activo) { }

    private final ProductoService productoService;
    private final VarianteProductoService varianteService;

    public ProductoController(ProductoService productoService, VarianteProductoService varianteService) {
        this.productoService = productoService;
        this.varianteService = varianteService;
    }

    @GetMapping("/catalogo")
    public List<VarianteProductoDTO> catalogo(@RequestParam(required = false) String categoria,
                                              @RequestParam(required = false) String marca,
                                              @RequestParam(required = false) String texto,
                                              @RequestParam(required = false) String acabado,
                                              @RequestParam(required = false) String orden) {
        return varianteService.catalogo(categoria, marca, texto, acabado, orden);
    }

    @GetMapping("/filtros")
    public Map<String, Object> filtros() {
        return varianteService.filtros();
    }

    @GetMapping("/combo-top")
    public VarianteProductoDTO.ComboTopVentas comboTop() {
        return varianteService.comboTopVentas();
    }

    @GetMapping("/ultimas-unidades")
    public List<VarianteProductoDTO> ultimasUnidades() {
        return varianteService.ultimasUnidades();
    }

    @DeleteMapping("/admin/productos/{id}")
    public Map<String, Object> eliminarProducto(@PathVariable int id) {
        return productoService.eliminarProducto(id);
    }

    @PutMapping("/admin/productos/{id}/visibilidad")
    public Map<String, Object> visibilidad(@PathVariable int id, @Valid @RequestBody Visibilidad req) {
        productoService.cambiarVisibilidadProducto(id, req.activo());
        return Map.of("ok", true, "mensaje", req.activo() ? "Producto visible en la tienda" : "Producto oculto de la tienda");
    }

    /** Sube una imagen (producto o banner) y devuelve su ruta /uploads/... */
    @PostMapping("/admin/imagenes")
    public Map<String, String> subirImagen(@RequestParam("imagen") MultipartFile imagen) {
        return Map.of("url", productoService.subirImagen(imagen));
    }

    /** Importa el archivo subido; si no se envía archivo, importa data-import/catalogo_inicial.txt */
    @PostMapping("/admin/importar")
    public VarianteProductoDTO.ResultadoImportacion importar(@RequestParam(value = "archivo", required = false) MultipartFile archivo)
            throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            return varianteService.importarCatalogoInicial();
        }
        String nombre = archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename().toLowerCase();
        if (!nombre.endsWith(".txt")) {
            throw new InvalidDataException("Solo se permiten archivos .txt");
        }
        return varianteService.importarCatalogo(archivo.getInputStream());
    }
}
