package GlowLab.Backend.service;

import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.VarianteProductoDTO;
import GlowLab.Backend.entity.Categoria;
import GlowLab.Backend.entity.Marca;
import GlowLab.Backend.entity.Producto;
import GlowLab.Backend.entity.VarianteProducto;
import GlowLab.Backend.repository.AlertaStockRepository;
import GlowLab.Backend.repository.DetalleVentaRepository;
import GlowLab.Backend.repository.ProductoRepository;
import GlowLab.Backend.repository.VarianteProductoRepository;
import GlowLab.Backend.util.ArchivoTxtUtil;
import GlowLab.Backend.util.ArchivoTxtUtil.FilaCatalogo;
import GlowLab.Backend.util.ArchivoTxtUtil.LecturaCatalogo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/**
 * Tonos (variantes) de los productos: catálogo con filtros (lambdas), Kit Top Ventas,
 * inventario del admin, stock e importación del catálogo desde un .txt.
 */
@Service
public class VarianteProductoService {

    /** Candado compartido: solo un hilo a la vez valida y descuenta stock en una compra (ver VentaService). */
    public static final Object CANDADO_STOCK = new Object();

    private final VarianteProductoRepository varianteRepository;
    private final ProductoRepository productoRepository;
    private final DetalleVentaRepository detalleRepository;
    private final AlertaStockRepository alertaRepository;
    private final ProductoService productoService;
    private final MarcaService marcaService;
    private final CategoriaService categoriaService;
    private final AlertaStockService alertaService;
    private final ArchivoTxtUtil archivoTxt;
    private final int comboCantidad;
    private final int comboPorcentaje;

    public VarianteProductoService(VarianteProductoRepository varianteRepository, ProductoRepository productoRepository,
                                   DetalleVentaRepository detalleRepository, AlertaStockRepository alertaRepository,
                                   ProductoService productoService, MarcaService marcaService,
                                   CategoriaService categoriaService, AlertaStockService alertaService,
                                   ArchivoTxtUtil archivoTxt,
                                   @Value("${glowlab.combo.cantidad:3}") int comboCantidad,
                                   @Value("${glowlab.combo.porcentaje:15}") int comboPorcentaje) {
        this.varianteRepository = varianteRepository;
        this.productoRepository = productoRepository;
        this.detalleRepository = detalleRepository;
        this.alertaRepository = alertaRepository;
        this.productoService = productoService;
        this.marcaService = marcaService;
        this.categoriaService = categoriaService;
        this.alertaService = alertaService;
        this.archivoTxt = archivoTxt;
        this.comboCantidad = comboCantidad;
        this.comboPorcentaje = comboPorcentaje;
    }

    // =====================================================================
    //  Conversión entidad -> DTO (variante con su producto, marca, categoría y unidades vendidas)
    // =====================================================================

    private VarianteProductoDTO aDTO(VarianteProducto v, int totalVendido) {
        Producto p = v.getProducto();
        VarianteProductoDTO d = new VarianteProductoDTO();
        d.setIdVariante(v.getIdVariante());
        d.setIdProducto(p.getIdProducto());
        d.setProducto(p.getNombre());
        d.setDescripcion(p.getDescripcion());
        d.setMarca(p.getMarca().getNombre());
        d.setCategoria(p.getCategoria().getNombre());
        d.setActivo(p.isActivo());
        d.setCodigoSku(v.getCodigoSku());
        d.setTono(v.getTono());
        d.setCodigoHex(v.getCodigoHex());
        d.setImagenUrl(v.getImagenUrl());
        d.setAcabado(v.getAcabado());
        d.setPrecio(v.getPrecio());
        d.setStockActual(v.getStockActual());
        d.setStockMinimo(v.getStockMinimo());
        d.setFechaVencimiento(v.getFechaVencimiento());
        d.setTotalVendido(totalVendido);
        d.setExclusivo(p.isExclusivo());
        d.setFrase(p.getFrase());
        d.setBeneficios(p.getBeneficios());
        d.setModoUso(p.getModoUso());
        return d;
    }

    private Map<Integer, Integer> vendidosPorVariante() {
        return detalleRepository.vendidosPorVariante().stream()
                .collect(Collectors.toMap(f -> (Integer) f[0], f -> ((Number) f[1]).intValue()));
    }

    private List<VarianteProductoDTO> aDTOs(List<VarianteProducto> lista) {
        Map<Integer, Integer> vendidos = vendidosPorVariante();
        return lista.stream().map(v -> aDTO(v, vendidos.getOrDefault(v.getIdVariante(), 0))).toList();
    }

    @Transactional(readOnly = true)
    public List<VarianteProductoDTO> listar(boolean soloActivos) {
        return aDTOs(soloActivos ? varianteRepository.listarActivas() : varianteRepository.listarTodas());
    }

    @Transactional(readOnly = true)
    public Optional<VarianteProductoDTO> buscar(int idVariante) {
        return varianteRepository.buscarConProducto(idVariante)
                .map(v -> aDTO(v, (int) detalleRepository.vendidosDe(idVariante)));
    }

    // =====================================================================
    //  CATÁLOGO (filtros y orden con expresiones lambda)
    // =====================================================================

    @Transactional(readOnly = true)
    public List<VarianteProductoDTO> catalogo(String categoria, String marca, String texto, String acabado, String orden) {
        Predicate<VarianteProductoDTO> filtro = v -> true;

        if (tieneValor(categoria)) {
            filtro = filtro.and(v -> v.getCategoria().equalsIgnoreCase(categoria));
        }
        if (tieneValor(marca)) {
            filtro = filtro.and(v -> v.getMarca().equalsIgnoreCase(marca));
        }
        if (tieneValor(acabado)) {
            filtro = filtro.and(v -> v.getAcabado().equalsIgnoreCase(acabado));
        }
        if (tieneValor(texto)) {
            String t = texto.trim().toLowerCase();
            filtro = filtro.and(v -> (v.getProducto() + " " + v.getTono() + " " + v.getMarca() + " "
                    + v.getCategoria() + " " + v.getCodigoSku()).toLowerCase().contains(t));
        }

        Comparator<VarianteProductoDTO> comparador = switch (orden == null ? "" : orden) {
            case "precio_asc" -> Comparator.comparing(VarianteProductoDTO::getPrecio);
            case "precio_desc" -> Comparator.comparing(VarianteProductoDTO::getPrecio).reversed();
            case "vendidos" -> Comparator.comparingInt(VarianteProductoDTO::getTotalVendido).reversed();
            case "nombre" -> Comparator.comparing(VarianteProductoDTO::getProducto);
            default -> Comparator.comparing(VarianteProductoDTO::getCategoria).thenComparing(VarianteProductoDTO::getProducto);
        };

        return listar(true).stream()
                .filter(filtro)
                .sorted(comparador)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filtros() {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("categorias", categoriaService.nombres());
        f.put("categoriasInfo", categoriaService.categorias());
        f.put("marcas", marcaService.nombres());
        f.put("acabados", listar(true).stream().map(VarianteProductoDTO::getAcabado).distinct().sorted().toList());
        return f;
    }

    /** Variantes en últimas unidades (para el bloque de alertas de la página de inicio). */
    @Transactional(readOnly = true)
    public List<VarianteProductoDTO> ultimasUnidades() {
        return listar(true).stream()
                .filter(v -> v.isStockBajo() && !v.isAgotado())
                .sorted(Comparator.comparingInt(VarianteProductoDTO::getStockActual))
                .limit(4)
                .toList();
    }

    private boolean tieneValor(String s) {
        return s != null && !s.isBlank() && !"todas".equalsIgnoreCase(s) && !"todos".equalsIgnoreCase(s);
    }

    /** Kit Top Ventas: el tono más vendido de cada categoría con el descuento del combo. */
    @Transactional(readOnly = true)
    public VarianteProductoDTO.ComboTopVentas comboTopVentas() {
        List<Integer> ids = varianteRepository.idsTopVentas(comboCantidad);
        Map<Integer, VarianteProducto> porId = ids.isEmpty() ? Map.of()
                : varianteRepository.buscarConProducto(ids).stream()
                        .collect(Collectors.toMap(VarianteProducto::getIdVariante, Function.identity()));
        Map<Integer, Integer> vendidos = vendidosPorVariante();
        List<VarianteProductoDTO> piezas = ids.stream()
                .map(porId::get)
                .map(v -> aDTO(v, vendidos.getOrDefault(v.getIdVariante(), 0)))
                .toList();
        return new VarianteProductoDTO.ComboTopVentas(new ArrayList<>(piezas), comboPorcentaje);
    }

    // =====================================================================
    //  ADMINISTRADOR: inventario y tonos
    // =====================================================================

    @Transactional(readOnly = true)
    public List<VarianteProductoDTO> inventario() {
        return listar(false);
    }

    @Transactional
    public VarianteProductoDTO crearVariante(VarianteProductoDTO.Datos d) {
        validarDatosVariante(d, true);
        // Si el admin no escribe el código, se genera solo con el contador de la categoría (GL-UNA-01, GL-UNA-02...).
        String skuEscrito = tieneTexto(d.sku()) ? d.sku().trim().toUpperCase() : null;
        if (skuEscrito != null && varianteRepository.existsByCodigoSku(skuEscrito)) {
            throw new BusinessConflictException("Ya existe una variante con el SKU " + skuEscrito);
        }
        Marca marca = marcaService.obtenerOCrear(d.marca().trim());
        Categoria categoria = categoriaService.obtenerOCrear(d.categoria().trim());
        String sku = skuEscrito != null ? skuEscrito : categoriaService.reservarCodigo(categoria);
        Producto producto = productoService.obtenerOCrear(marca, categoria, d.producto().trim(),
                d.descripcion() == null ? null : d.descripcion().trim());
        productoService.guardarFicha(producto, d);

        VarianteProducto v = new VarianteProducto();
        v.setProducto(producto);
        v.setCodigoSku(sku);
        v.setTono(d.tono().trim());
        v.setCodigoHex(d.codigoHex().toUpperCase());
        v.setImagenUrl(ProductoService.limpiarImagen(d.imagenUrl()));
        v.setAcabado(d.acabado().trim());
        v.setPrecio(d.precio());
        v.setStockActual(d.stockActual());
        v.setStockMinimo(d.stockMinimo());
        v.setFechaVencimiento(d.fechaVencimiento());
        v = varianteRepository.saveAndFlush(v);
        alertaService.revisarAlertaManual(v.getIdVariante());
        return buscar(v.getIdVariante()).orElseThrow();
    }

    /**
     * Edita un tono. Si llegan marca/categoría/producto también actualiza el producto
     * (esos datos son compartidos por todos los tonos de ese producto).
     * Si llega stockActual, lo fija. Todo en una transacción: si algo falla, no se guarda nada.
     */
    @Transactional
    public VarianteProductoDTO actualizarVariante(int idVariante, VarianteProductoDTO.Datos d) {
        validarDatosVariante(d, false);
        VarianteProducto v = varianteRepository.findById(idVariante)
                .orElseThrow(() -> new ResourceNotFoundException("La variante #" + idVariante + " no existe."));

        if (tieneTexto(d.producto()) && tieneTexto(d.marca()) && tieneTexto(d.categoria())) {
            Producto p = v.getProducto();
            p.setMarca(marcaService.obtenerOCrear(d.marca().trim()));
            p.setCategoria(categoriaService.obtenerOCrear(d.categoria().trim()));
            p.setNombre(d.producto().trim());
            p.setDescripcion(d.descripcion() == null || d.descripcion().isBlank() ? null : d.descripcion().trim());
            productoService.guardarFicha(p, d);
        }
        v.setTono(d.tono().trim());
        v.setCodigoHex(d.codigoHex().toUpperCase());
        v.setImagenUrl(ProductoService.limpiarImagen(d.imagenUrl()));
        v.setAcabado(d.acabado().trim());
        v.setPrecio(d.precio());
        v.setStockMinimo(d.stockMinimo());
        v.setFechaVencimiento(d.fechaVencimiento());

        if (d.stockActual() != null) {
            if (d.stockActual() < 0) throw new InvalidDataException("El stock no puede ser negativo.");
            varianteRepository.fijarStock(idVariante, d.stockActual());
        }
        varianteRepository.flush();
        alertaService.revisarAlertaManual(idVariante);
        return buscar(idVariante).orElseThrow();
    }

    /** Elimina un tono. Si ya se vendió, no se borra para conservar el historial de ventas. */
    @Transactional
    public String eliminarVariante(int idVariante) {
        VarianteProducto v = varianteRepository.findById(idVariante)
                .orElseThrow(() -> new ResourceNotFoundException("La variante #" + idVariante + " no existe."));
        if (detalleRepository.existsByVarianteIdVariante(idVariante)) {
            throw new BusinessConflictException("El tono " + v.getTono() + " ya tiene ventas registradas y no se puede borrar "
                    + "(se perdería el historial). Puedes ocultar el producto para que no aparezca en la tienda.");
        }
        String sku = v.getCodigoSku();
        int idProducto = v.getProducto().getIdProducto();
        alertaRepository.eliminarDeVariante(idVariante);
        varianteRepository.deleteById(idVariante);
        varianteRepository.flush();
        if (varianteRepository.countByProductoIdProducto(idProducto) == 0) {
            productoRepository.deleteById(idProducto);
        }
        return "Tono " + sku + " eliminado.";
    }

    /** Repone stock con un UPDATE atómico (stock = stock + cantidad). */
    @Transactional
    public VarianteProductoDTO reponerStock(int idVariante, int cantidad) {
        if (cantidad <= 0) {
            throw new InvalidDataException("La cantidad a reponer debe ser mayor que 0.");
        }
        if (varianteRepository.reponerStock(idVariante, cantidad) == 0) {
            throw new ResourceNotFoundException("La variante #" + idVariante + " no existe.");
        }
        VarianteProductoDTO v = buscar(idVariante).orElseThrow();
        if (!v.isStockBajo()) {
            alertaService.atenderDeVariante(idVariante);
        }
        return v;
    }

    private void validarDatosVariante(VarianteProductoDTO.Datos d, boolean nueva) {
        List<String> errores = new ArrayList<>();
        if (nueva) {
            if (!tieneTexto(d.marca())) errores.add("marca");
            if (!tieneTexto(d.categoria())) errores.add("categoría");
            if (!tieneTexto(d.producto())) errores.add("producto");
            if (d.stockActual() == null || d.stockActual() < 0) errores.add("stock actual (≥ 0)");
        }
        if (!tieneTexto(d.tono())) errores.add("tono");
        if (!tieneTexto(d.acabado())) errores.add("acabado");
        if (d.codigoHex() == null || !d.codigoHex().matches("#[0-9A-Fa-f]{6}")) errores.add("color hex (#RRGGBB)");
        if (d.precio() == null || d.precio().compareTo(BigDecimal.ZERO) <= 0) errores.add("precio (> 0)");
        if (d.stockMinimo() == null || d.stockMinimo() < 0) errores.add("stock mínimo (≥ 0)");
        if (d.fechaVencimiento() == null) errores.add("fecha de vencimiento");
        if (!errores.isEmpty()) {
            throw new InvalidDataException("Revisa estos campos: " + String.join(", ", errores));
        }
    }

    // =====================================================================
    //  IMPORTAR .txt (BufferedReader). Cada fila se guarda por separado:
    //  una fila con error no deshace las que ya se cargaron.
    // =====================================================================

    public VarianteProductoDTO.ResultadoImportacion importarCatalogoInicial() {
        try (InputStream in = new ClassPathResource("data-import/catalogo_inicial.txt").getInputStream()) {
            return importarCatalogo(in);
        } catch (IOException e) {
            throw new UncheckedIOException("No se encontró data-import/catalogo_inicial.txt", e);
        }
    }

    public VarianteProductoDTO.ResultadoImportacion importarCatalogo(InputStream entrada) {
        LecturaCatalogo lectura = archivoTxt.leerCatalogo(entrada);
        List<String> errores = new ArrayList<>(lectura.errores());
        List<String> omitidos = new ArrayList<>();
        int cargados = 0;

        for (FilaCatalogo f : lectura.filas()) {
            if (varianteRepository.existsByCodigoSku(f.sku())) {
                omitidos.add(f.sku() + " (ya existía)");
                continue;
            }
            try {
                Marca marca = marcaService.obtenerOCrear(f.marca());
                Categoria categoria = categoriaService.obtenerOCrear(f.categoria());
                Producto producto = productoService.obtenerOCrear(marca, categoria, f.producto(), f.descripcion());
                VarianteProducto v = new VarianteProducto();
                v.setProducto(producto);
                v.setCodigoSku(f.sku());
                v.setTono(f.tono());
                v.setCodigoHex(f.codigoHex());
                v.setImagenUrl(ProductoService.limpiarImagen(f.imagenUrl()));
                v.setAcabado(f.acabado());
                v.setPrecio(f.precio());
                v.setStockActual(f.stockActual());
                v.setStockMinimo(f.stockMinimo());
                v.setFechaVencimiento(f.fechaVencimiento());
                varianteRepository.save(v);
                cargados++;
            } catch (Exception e) {
                errores.add("Línea " + f.numeroLinea() + " (" + f.sku() + "): " + e.getMessage());
            }
        }
        int leidos = lectura.filas().size() + lectura.errores().size();
        return new VarianteProductoDTO.ResultadoImportacion(leidos, cargados, omitidos.size(), errores, omitidos);
    }
}
