package GlowLab.Backend.service;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

import static GlowLab.Backend.util.TextoUtil.recortar;

/** Productos: datos compartidos por sus tonos, ficha (frase, beneficios, modo de uso), visibilidad y eliminación. */
@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final VarianteProductoRepository varianteRepository;
    private final AlertaStockRepository alertaRepository;
    private final DetalleVentaRepository detalleRepository;
    private final ArchivoTxtUtil archivoTxt;

    public ProductoService(ProductoRepository productoRepository, VarianteProductoRepository varianteRepository,
                           AlertaStockRepository alertaRepository, DetalleVentaRepository detalleRepository,
                           ArchivoTxtUtil archivoTxt) {
        this.productoRepository = productoRepository;
        this.varianteRepository = varianteRepository;
        this.alertaRepository = alertaRepository;
        this.detalleRepository = detalleRepository;
        this.archivoTxt = archivoTxt;
    }

    /** Busca un producto por nombre + marca; si no existe lo crea (visible en la tienda). */
    @Transactional
    public Producto obtenerOCrear(Marca marca, Categoria categoria, String nombre, String descripcion) {
        return productoRepository.findFirstByNombreAndMarcaIdMarca(nombre, marca.getIdMarca()).orElseGet(() -> {
            Producto p = new Producto();
            p.setMarca(marca);
            p.setCategoria(categoria);
            p.setNombre(nombre);
            p.setDescripcion(descripcion);
            p.setActivo(true);
            return productoRepository.save(p);
        });
    }

    /** Guarda la ficha del producto si el formulario la trae (exclusivo, frase del banner, beneficios, modo de uso). */
    public void guardarFicha(Producto p, VarianteProductoDTO.Datos d) {
        if (d.exclusivo() == null && d.frase() == null && d.beneficios() == null && d.modoUso() == null) return;
        p.setExclusivo(Boolean.TRUE.equals(d.exclusivo()));
        p.setFrase(recortar(d.frase(), 160));
        p.setBeneficios(recortar(d.beneficios(), 600));
        p.setModoUso(recortar(d.modoUso(), 400));
    }

    /**
     * Elimina un producto completo. Si alguno de sus tonos ya se vendió,
     * en lugar de borrarlo lo oculta (activo = FALSE) para conservar el historial.
     */
    @Transactional
    public Map<String, Object> eliminarProducto(int idProducto) {
        Map<String, Object> r = new LinkedHashMap<>();
        if (detalleRepository.existsByVarianteProductoIdProducto(idProducto)) {
            productoRepository.findById(idProducto).ifPresent(p -> p.setActivo(false));
            r.put("eliminado", false);
            r.put("mensaje", "El producto tiene ventas registradas: se ocultó de la tienda en lugar de borrarse.");
            return r;
        }
        Producto p = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResourceNotFoundException("El producto #" + idProducto + " no existe."));
        borrarConTonos(p);
        r.put("eliminado", true);
        r.put("mensaje", "Producto eliminado con todos sus tonos.");
        return r;
    }

    /** Borra un producto con todos sus tonos y alertas (solo se usa si no tiene ventas). */
    void borrarConTonos(Producto p) {
        for (VarianteProducto v : varianteRepository.findByProductoIdProducto(p.getIdProducto())) {
            alertaRepository.eliminarDeVariante(v.getIdVariante());
            varianteRepository.deleteById(v.getIdVariante());
        }
        varianteRepository.flush();
        productoRepository.deleteById(p.getIdProducto());
    }

    @Transactional
    public void cambiarVisibilidadProducto(int idProducto, boolean activo) {
        Producto p = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResourceNotFoundException("El producto #" + idProducto + " no existe."));
        p.setActivo(activo);
    }

    public String subirImagen(MultipartFile archivo) {
        return archivoTxt.guardarImagen(archivo);
    }

    /** Acepta vacío (sin imagen), rutas /uploads/... o enlaces http(s). */
    public static String limpiarImagen(String url) {
        if (url == null || url.isBlank()) return null;
        String u = url.trim();
        if (u.length() > 500) throw new InvalidDataException("El enlace de la imagen es demasiado largo.");
        if (!(u.startsWith("/uploads/") || u.startsWith("https://") || u.startsWith("http://"))) {
            throw new InvalidDataException("La imagen debe ser un archivo subido o un enlace que empiece por https://");
        }
        return u;
    }

    /** Frases y fichas de ejemplo para los productos iniciales que aún no tienen ficha (el admin puede cambiarlas). */
    @Transactional
    public void fichasIniciales() {
        String[][] fichas = {
            {"Labial Líquido Velvet", "¿Quieres unos labios hidratados y con color? Este es tu labial indicado",
             "Color intenso desde la primera capa\nTextura aterciopelada que no reseca\nLarga duración: hasta 8 horas",
             "Exfolia e hidrata tus labios\nDelinea el contorno con la punta del aplicador\nRellena desde el centro hacia afuera"},
            {"Rubor Líquido Dewy", "Para unas mejillas frescas y luminosas, este rubor es perfecto",
             "Acabado natural y jugoso\nSe difumina fácilmente con los dedos\nColor modulable: de sutil a intenso",
             "Aplica dos puntos en la parte alta de la mejilla\nDifumina hacia la sien con toques suaves\nAñade otra capa si quieres más color"},
            {"Máscara de Pestañas Lift", "¿Sueñas con pestañas largas y curvas? Esta máscara las levanta por ti",
             "Alarga y separa cada pestaña\nCurva que dura todo el día\nNo se corre ni deja grumos",
             "Riza tus pestañas si lo deseas\nPasa el cepillo desde la raíz en zigzag\nAplica una segunda capa antes de que seque"},
            {"Sérum Iluminador Glow", "Para una piel más suave y radiante, este sérum es perfecto",
             "Hidratación profunda por 24 horas\nAporta luminosidad natural\nPrepara la piel para el maquillaje",
             "Limpia y seca tu rostro\nAplica 2 o 3 gotas con las yemas de los dedos\nMasajea suavemente hasta absorber"},
            {"Gloss Sunflower Shine", "¿Quieres labios jugosos con brillo de girasol? Este gloss es para ti",
             "Brillo espejo sin sensación pegajosa\nAceite de girasol que nutre y suaviza\nSe usa solo o sobre tu labial favorito",
             "Aplica una capa en el centro del labio inferior\nPresiona los labios para repartir el brillo\nRetoca durante el día cuando quieras"},
            {"Base Fluida Skin Silk", "Para una piel más suave y uniforme, esta base es perfecta",
             "Cobertura media que se siente ligera\nAcabado natural tipo segunda piel\nNo obstruye los poros",
             "Hidrata tu rostro antes de aplicar\nColoca pequeños puntos en frente, mejillas y mentón\nDifumina hacia afuera con brocha o esponja húmeda"},
            {"Paleta Girasol Dorado", "¿Quieres una mirada cálida y luminosa? Esta paleta lo tiene todo",
             "9 tonos mate y metalizados combinables\nAlta pigmentación que se difumina fácil\nLooks de día y de noche en una sola paleta",
             "Aplica un tono mate claro en todo el párpado\nMarca la cuenca con un tono medio\nIlumina el centro con un metalizado dorado"},
            {"Delineador Precision Ink", "¿Sueñas con un delineado perfecto? Esta punta fina lo hace por ti",
             "Punta ultrafina para trazos precisos\nResistente al agua y al sudor\nNegro intenso que no se cuartea",
             "Apoya el codo para tener pulso firme\nTraza desde el centro hacia el extremo del ojo\nUne con la línea del lagrimal en trazos cortos"},
            {"Bálsamo Labial Nutritivo", "Para unos labios más suaves y protegidos, este bálsamo es perfecto",
             "Manteca de karité que repara los labios secos\nVitamina E antioxidante\nBase ideal antes del labial",
             "Aplica sobre los labios limpios\nÚsalo antes de dormir para una reparación intensa\nReaplica las veces que necesites"},
        };
        for (String[] f : fichas) {
            productoRepository.findByNombre(f[0]).stream()
                    .filter(p -> p.getFrase() == null && p.getBeneficios() == null)
                    .forEach(p -> {
                        p.setFrase(f[1]);
                        p.setBeneficios(f[2]);
                        p.setModoUso(f[3]);
                    });
        }
        productoRepository.findByNombre("Sérum Iluminador Glow").forEach(p -> p.setExclusivo(true));
    }
}
