package GlowLab.Backend.service;

import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.dto.CategoriaDTO;
import GlowLab.Backend.entity.Categoria;
import GlowLab.Backend.repository.CategoriaRepository;
import GlowLab.Backend.repository.ProductoRepository;
import GlowLab.Backend.repository.VarianteProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/**
 * Categorías del catálogo: el admin puede crear, renombrar, cambiar el ícono y eliminar.
 * Cada categoría reparte los códigos de sus tonos: GL-{prefijo}-{número}, con el número
 * subiendo de uno en uno en la base de datos (columna ultimo_codigo).
 */
@Service
public class CategoriaService {

    /** Íconos SVG disponibles (categorías y avatares prediseñados). Deben existir también en app.js. */
    public static final Set<String> ICONOS = Set.of("labial", "brocha", "ojo", "gota", "esmalte", "perfume", "pincel",
            "espejo", "estrella", "corazon", "hoja", "sol", "girasol");

    /** Inicio de todos los códigos de la tienda: GL-LAB-01, GL-UNA-01... */
    public static final String INICIO_CODIGO = "GL";

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final VarianteProductoRepository varianteRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProductoRepository productoRepository,
                            VarianteProductoRepository varianteRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.varianteRepository = varianteRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDTO> categorias() {
        return categoriaRepository.listarConTotales();
    }

    @Transactional(readOnly = true)
    public List<String> nombres() {
        return categoriaRepository.findAllByOrderByIdCategoriaAsc().stream().map(Categoria::getNombre).toList();
    }

    /** Busca la categoría por nombre; si no existe la crea con el ícono por defecto. */
    @Transactional
    public Categoria obtenerOCrear(String nombre) {
        return categoriaRepository.findByNombre(nombre).orElseGet(() -> {
            Categoria c = new Categoria();
            c.setNombre(nombre);
            c.setIcono("estrella");
            c.setPrefijo(prefijoLibre(nombre, 0));
            return categoriaRepository.save(c);
        });
    }

    @Transactional
    public List<CategoriaDTO> crearCategoria(CategoriaDTO.Datos d) {
        String[] v = validarCategoria(d, 0);
        Categoria c = new Categoria();
        c.setNombre(v[0]);
        c.setIcono(v[1]);
        c.setPrefijo(v[2] != null ? v[2] : prefijoLibre(v[0], 0));
        categoriaRepository.saveAndFlush(c);
        return categorias();
    }

    @Transactional
    public List<CategoriaDTO> actualizarCategoria(int id, CategoriaDTO.Datos d) {
        String[] v = validarCategoria(d, id);
        Categoria c = categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La categoría #" + id + " no existe."));
        c.setNombre(v[0]);
        c.setIcono(v[1]);
        if (v[2] != null) {
            c.setPrefijo(v[2]); // los tonos que ya existían conservan su código; los nuevos usan el prefijo nuevo
        } else if (c.getPrefijo() == null) {
            c.setPrefijo(prefijoLibre(v[0], id));
        }
        categoriaRepository.flush();
        return categorias();
    }

    @Transactional
    public List<CategoriaDTO> eliminarCategoria(int id) {
        long productos = productoRepository.countByCategoriaIdCategoria(id);
        if (productos > 0) {
            throw new BusinessConflictException("No se puede eliminar: la categoría tiene " + productos
                    + " producto(s). Muévelos a otra categoría primero.");
        }
        if (!categoriaRepository.existsById(id)) throw new ResourceNotFoundException("La categoría #" + id + " no existe.");
        categoriaRepository.deleteById(id);
        categoriaRepository.flush();
        return categorias();
    }

    // =====================================================================
    //  CÓDIGOS AUTOMÁTICOS DE LOS TONOS (GL-UNA-01, GL-UNA-02...)
    // =====================================================================

    /**
     * Reserva el próximo código de la categoría. Debe llamarse dentro de la transacción que guarda el tono:
     * el UPDATE deja la fila bloqueada hasta el commit, así que nadie más recibe el mismo número.
     * Si el código ya existe (por ejemplo, uno escrito a mano o importado del .txt), salta al siguiente.
     */
    @Transactional
    public String reservarCodigo(Categoria categoria) {
        String prefijo = asegurarPrefijo(categoria);
        String codigo;
        do {
            categoriaRepository.incrementarCodigo(categoria.getIdCategoria());
            codigo = armarCodigo(prefijo, categoriaRepository.ultimoCodigo(categoria.getIdCategoria()));
        } while (varianteRepository.existsByCodigoSku(codigo));
        return codigo;
    }

    /**
     * Al arrancar: las categorías creadas antes de este cambio reciben su prefijo (Labios → LAB) y su contador
     * arranca en el número más alto que ya usan sus tonos (GL-LAB-02 → 2), para que el próximo sea GL-LAB-03.
     */
    @Transactional
    public void asignarPrefijosFaltantes() {
        for (Categoria c : categoriaRepository.findAllByOrderByIdCategoriaAsc()) {
            if (c.getPrefijo() != null && !c.getPrefijo().isBlank()) continue;
            String prefijo = prefijoLibre(c.getNombre(), c.getIdCategoria());
            c.setPrefijo(prefijo);
            String inicio = INICIO_CODIGO + "-" + prefijo + "-";
            int mayor = categoriaRepository.codigosDeLaCategoria(c.getIdCategoria()).stream()
                    .filter(sku -> sku != null && sku.startsWith(inicio))
                    .map(sku -> sku.substring(inicio.length()))
                    .filter(n -> n.matches("\\d{1,6}"))
                    .mapToInt(Integer::parseInt)
                    .max().orElse(0);
            c.setUltimoCodigo(Math.max(c.getUltimoCodigo(), mayor));
            categoriaRepository.saveAndFlush(c);
        }
    }

    /** Vista previa del próximo código (no lo reserva). Para mostrarlo en el formulario del admin. */
    @Transactional
    public CategoriaDTO.SiguienteCodigo siguienteCodigo(String nombreCategoria) {
        if (!tieneTexto(nombreCategoria)) throw new InvalidDataException("Elige la categoría.");
        Categoria c = categoriaRepository.findByNombre(nombreCategoria.trim())
                .orElseThrow(() -> new ResourceNotFoundException("La categoría " + nombreCategoria + " no existe."));
        String prefijo = asegurarPrefijo(c);
        int numero = c.getUltimoCodigo();
        String codigo;
        do {
            codigo = armarCodigo(prefijo, ++numero);
        } while (varianteRepository.existsByCodigoSku(codigo));
        return new CategoriaDTO.SiguienteCodigo(c.getNombre(), codigo);
    }

    /** GL + prefijo + número con mínimo dos cifras: GL-UNA-01 ... GL-UNA-99, GL-UNA-100. */
    static String armarCodigo(String prefijo, int numero) {
        return String.format("%s-%s-%02d", INICIO_CODIGO, prefijo, numero);
    }

    /** Las categorías que existían antes de este cambio no tienen prefijo: se les asigna la primera vez. */
    private String asegurarPrefijo(Categoria c) {
        if (c.getPrefijo() == null || c.getPrefijo().isBlank()) {
            c.setPrefijo(prefijoLibre(c.getNombre(), c.getIdCategoria() == null ? 0 : c.getIdCategoria()));
            categoriaRepository.saveAndFlush(c);
        }
        return c.getPrefijo();
    }

    /**
     * Saca las letras del nombre sin tildes ni ñ: "Uñas" → UNAS, "Fragancias" → FRAGANCIAS.
     * Si queda con menos de 2 letras usa "CAT".
     */
    static String letrasDe(String nombre) {
        String sinTildes = Normalizer.normalize(nombre == null ? "" : nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String letras = sinTildes.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        return letras.length() < 2 ? "CAT" : letras;
    }

    /**
     * Primer prefijo que no use otra categoría: las 3 primeras letras ("UNA"); si ya está ocupado,
     * 2 letras + un número ("UN2", "UN3"...).
     */
    private String prefijoLibre(String nombre, int idExcluido) {
        String letras = letrasDe(nombre);
        String base = letras.substring(0, Math.min(3, letras.length()));
        if (!categoriaRepository.existsByPrefijoAndIdCategoriaNot(base, idExcluido)) return base;
        String dos = letras.substring(0, 2);
        for (int i = 2; i < 100; i++) {
            String candidato = dos + i;
            if (!categoriaRepository.existsByPrefijoAndIdCategoriaNot(candidato, idExcluido)) return candidato;
        }
        throw new BusinessConflictException("No se pudo generar un prefijo para " + nombre + ". Escríbelo tú.");
    }

    private String[] validarCategoria(CategoriaDTO.Datos d, int id) {
        if (d == null || !tieneTexto(d.nombre())) throw new InvalidDataException("Escribe el nombre de la categoría.");
        String nombre = d.nombre().trim();
        if (nombre.length() > 60) throw new InvalidDataException("Máximo 60 caracteres.");
        if (categoriaRepository.existsByNombreAndIdCategoriaNot(nombre, id)) throw new BusinessConflictException("Ya existe la categoría " + nombre + ".");
        String icono = tieneTexto(d.icono()) && ICONOS.contains(d.icono().trim()) ? d.icono().trim() : "estrella";
        String prefijo = null;
        if (tieneTexto(d.prefijo())) {
            prefijo = d.prefijo().trim().toUpperCase(Locale.ROOT);
            if (!prefijo.matches("[A-Z]{2,5}")) {
                throw new InvalidDataException("El prefijo debe tener de 2 a 5 letras, sin tildes ni números.");
            }
            if (categoriaRepository.existsByPrefijoAndIdCategoriaNot(prefijo, id)) {
                throw new BusinessConflictException("Otra categoría ya usa el prefijo " + prefijo + ".");
            }
        }
        return new String[]{nombre, icono, prefijo};
    }
}
