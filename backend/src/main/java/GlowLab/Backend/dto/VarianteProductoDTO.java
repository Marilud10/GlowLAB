package GlowLab.Backend.dto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Tono de un producto (la unidad que se vende y tiene stock), con los datos de su producto, marca y categoría.
 * <p>
 * <b>Salida</b> del catálogo (GET /api/catalogo, GET /api/ultimas-unidades) y del inventario del admin. No se valida: lo arma el servidor a partir de la base de datos.
 * El record {@link Datos} es la <b>entrada</b> del formulario de producto/tono del admin.
 */
public class VarianteProductoDTO {

    /** Identificador del tono. Ejemplo: {@code 7}. */
    private int idVariante;
    /** Producto al que pertenece. Ejemplo: {@code 3}. */
    private int idProducto;
    /** Nombre del producto. Ejemplo: {@code "Labial Líquido Velvet"}. */
    private String producto;
    /** Descripción del producto. Ejemplo: {@code "Acabado mate de larga duración."}. */
    private String descripcion;
    /** Marca. Ejemplo: {@code "GlowLab"}. */
    private String marca;
    /** Categoría. Ejemplo: {@code "Labios"}. */
    private String categoria;
    /** true si el producto se muestra en el catálogo. */
    private boolean activo;
    /** Código único del tono. Ejemplo: {@code "LAB-VEL-01"}. */
    private String codigoSku;
    /** Nombre del tono. Ejemplo: {@code "Nude Rosé"}. */
    private String tono;
    /** Color del tono en hexadecimal. Ejemplo: {@code "#E7A64B"}. */
    private String codigoHex;
    /** Foto del tono (opcional): {@code "/uploads/..."} o {@code "https://..."}. */
    private String imagenUrl;
    /** Acabado. Ejemplo: {@code "Mate"}. */
    private String acabado;
    /** Precio por unidad, en pesos. Ejemplo: {@code 45000.00}. */
    private BigDecimal precio;
    /** Unidades disponibles. Ejemplo: {@code 12}. */
    private int stockActual;
    /** Por debajo de este número se genera una alerta de stock. Ejemplo: {@code 5}. */
    private int stockMinimo;
    /** Fecha de vencimiento del lote. Ejemplo: {@code "2027-12-31"}. */
    private LocalDate fechaVencimiento;
    /** Unidades vendidas en total (define el Kit Top Ventas). Ejemplo: {@code 48}. */
    private int totalVendido;
    /** true si es un producto exclusivo (envía alertas por correo cuando está por agotarse). */
    private boolean exclusivo;
    /** Frase corta de la ficha (opcional). Ejemplo: {@code "Color intenso que no se transfiere"}. */
    private String frase;
    /** Beneficios, uno por línea (opcional). */
    private String beneficios;
    /** Modo de uso, un paso por línea (opcional). */
    private String modoUso;

    public VarianteProductoDTO() {
    }

    /** true si el stock actual es menor o igual al mínimo. */
    public boolean isStockBajo() {
        return stockActual <= stockMinimo;
    }

    /** true si no quedan unidades. */
    public boolean isAgotado() {
        return stockActual <= 0;
    }

    /** Estado para mostrar: {@code DISPONIBLE}, {@code ULTIMAS_UNIDADES} o {@code AGOTADO}. */
    public String getEstadoStock() {
        if (isAgotado()) return "AGOTADO";
        if (isStockBajo()) return "ULTIMAS_UNIDADES";
        return "DISPONIBLE";
    }

    public int getIdVariante() { return idVariante; }
    public void setIdVariante(int idVariante) { this.idVariante = idVariante; }
    public int getIdProducto() { return idProducto; }
    public void setIdProducto(int idProducto) { this.idProducto = idProducto; }
    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public String getCodigoSku() { return codigoSku; }
    public void setCodigoSku(String codigoSku) { this.codigoSku = codigoSku; }
    public String getTono() { return tono; }
    public void setTono(String tono) { this.tono = tono; }
    public String getCodigoHex() { return codigoHex; }
    public void setCodigoHex(String codigoHex) { this.codigoHex = codigoHex; }
    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; }
    public String getAcabado() { return acabado; }
    public void setAcabado(String acabado) { this.acabado = acabado; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }
    public int getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public boolean isExclusivo() { return exclusivo; }
    public void setExclusivo(boolean exclusivo) { this.exclusivo = exclusivo; }
    public String getFrase() { return frase; }
    public void setFrase(String frase) { this.frase = frase; }
    public String getBeneficios() { return beneficios; }
    public void setBeneficios(String beneficios) { this.beneficios = beneficios; }
    public String getModoUso() { return modoUso; }
    public void setModoUso(String modoUso) { this.modoUso = modoUso; }
    public int getTotalVendido() { return totalVendido; }
    public void setTotalVendido(int totalVendido) { this.totalVendido = totalVendido; }

    // ---- Datos que llegan o salen con este recurso
    // Las anotaciones de Jakarta Validation solo revisan FORMATO/ENTRADA (obligatorio, longitud, patrón, rango).
    // Si fallan, el controller ni siquiera llama al service y se responde 400 Bad Request con un
    // ValidationProblemDetail (errors: campo -> mensajes). Las REGLAS DE NEGOCIO (existencia, duplicados,
    // estados, stock, plazos) se validan en el service y responden 404 / 409 / 422.

    /**
     * Grupo de validación que solo se aplica al CREAR un tono (POST /api/admin/variantes).
     * Al editar, marca, categoría, producto y stock actual pueden no llegar. El SKU nunca es obligatorio: se genera solo.
     */
    public interface AlCrear { }

    /**
     * <b>Entrada</b> del formulario de producto/tono del admin: crear (POST /api/admin/variantes) o editar
     * (PUT /api/admin/variantes/{id}). Requiere Bearer de ADMIN. Los campos del grupo {@link AlCrear} solo se exigen al crear.
     *
     * @param marca            Marca. Obligatoria al crear (si no existe, se crea). Ejemplo: {@code "GlowLab"}.
     * @param categoria        Categoría. Obligatoria al crear. Ejemplo: {@code "Labios"}.
     * @param producto         Producto. Obligatorio al crear (si no existe, se crea). Ejemplo: {@code "Labial Líquido Velvet"}.
     * @param descripcion      Descripción del producto (opcional). Ejemplo: {@code "Acabado mate de larga duración."}.
     * @param sku              Código del tono (opcional). Si no llega, se genera solo con la categoría: GL-{prefijo}-{número},
     *                         por ejemplo {@code "GL-UNA-01"}. Si llega, que no se repita es regla de negocio (409).
     * @param tono             Nombre del tono. Obligatorio. Ejemplo: {@code "Coral Sol"}.
     * @param codigoHex        Color. Obligatorio, formato {@code #RRGGBB}. Ejemplo: {@code "#F2784B"}.
     * @param imagenUrl        Foto (opcional): {@code /uploads/...} o enlace http(s). Ejemplo: {@code "/uploads/coral.png"}.
     * @param acabado          Acabado. Obligatorio. Ejemplo: {@code "Satinado"}.
     * @param precio           Precio. Obligatorio, mayor que 0. Ejemplo: {@code 45000}.
     * @param stockActual      Stock. Obligatorio al crear; al editar es opcional (si llega, lo fija). Siempre 0 o más. Ejemplo: {@code 20}.
     * @param stockMinimo      Stock mínimo. Obligatorio, 0 o más. Ejemplo: {@code 5}.
     * @param fechaVencimiento Vencimiento. Obligatorio, formato {@code AAAA-MM-DD}. Ejemplo: {@code "2027-12-31"}.
     * @param exclusivo        Si es exclusivo (opcional). Ejemplo: {@code false}.
     * @param frase            Frase de la ficha (opcional). Ejemplo: {@code "Color intenso que no se transfiere"}.
     * @param beneficios       Beneficios, uno por línea (opcional). Ejemplo: {@code "Larga duración\nNo reseca"}.
     * @param modoUso          Modo de uso, un paso por línea (opcional). Ejemplo: {@code "Aplica desde el centro\nDeja secar 1 min"}.
     */
    public record Datos(
            @NotBlank(groups = AlCrear.class, message = "Escribe la marca.") String marca,
            @NotBlank(groups = AlCrear.class, message = "Escribe la categoría.") String categoria,
            @NotBlank(groups = AlCrear.class, message = "Escribe el producto.") String producto,
            String descripcion,
            String sku,
            @NotBlank(message = "Escribe el tono.") String tono,
            @NotNull(message = "Escribe el color hex (#RRGGBB).")
            @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "Escribe el color hex (#RRGGBB).") String codigoHex,
            String imagenUrl,
            @NotBlank(message = "Escribe el acabado.") String acabado,
            @NotNull(message = "El precio debe ser mayor que 0.")
            @Positive(message = "El precio debe ser mayor que 0.") BigDecimal precio,
            @NotNull(groups = AlCrear.class, message = "El stock actual debe ser 0 o más.")
            @PositiveOrZero(message = "El stock actual debe ser 0 o más.") Integer stockActual,
            @NotNull(message = "El stock mínimo debe ser 0 o más.")
            @PositiveOrZero(message = "El stock mínimo debe ser 0 o más.") Integer stockMinimo,
            @NotNull(message = "Elige la fecha de vencimiento.") LocalDate fechaVencimiento,
            Boolean exclusivo, String frase, String beneficios, String modoUso) { }

    /**
     * <b>Salida</b> de la importación del catálogo desde un archivo .txt (POST /api/admin/importar).
     *
     * @param leidos          Líneas con datos leídas del archivo. Ejemplo: {@code 15}.
     * @param cargados        Tonos creados o actualizados. Ejemplo: {@code 12}.
     * @param omitidos        Líneas omitidas porque el SKU ya existía. Ejemplo: {@code 2}.
     * @param errores         Líneas con error y su motivo. Ejemplo: {@code ["Línea 7: precio no válido"]}.
     * @param omitidosDetalle SKU de las líneas omitidas. Ejemplo: {@code ["LAB-VEL-01"]}.
     */
    public record ResultadoImportacion(int leidos, int cargados, int omitidos, List<String> errores, List<String> omitidosDetalle) { }

    /**
     * <b>Salida</b> de GET /api/combo-top: el Kit Top Ventas (los tonos más vendidos con descuento).
     * No se valida: lo arma el servidor a partir de la base de datos.
     */
    public static class ComboTopVentas {

        /** Nombre del kit. Ejemplo: {@code "Kit Top Ventas GlowLab"}. */
        private String nombre = "Kit Top Ventas GlowLab";
        /** Tonos más vendidos que forman el kit (uno de cada uno). */
        private List<VarianteProductoDTO> variantes = new ArrayList<>();
        /** Descuento del kit sobre la suma de precios, en %. Ejemplo: {@code 10}. */
        private int porcentajeDescuento;

        public ComboTopVentas() {
        }

        public ComboTopVentas(List<VarianteProductoDTO> variantes, int porcentajeDescuento) {
            this.variantes = variantes;
            this.porcentajeDescuento = porcentajeDescuento;
        }

        /** Factor a multiplicar por el precio normal. Ejemplo: 10 % de descuento → {@code 0.90}. */
        public BigDecimal getFactorPrecio() {
            return BigDecimal.ONE.subtract(BigDecimal.valueOf(porcentajeDescuento).movePointLeft(2));
        }

        /** Suma de los precios normales de las piezas. Ejemplo: {@code 135000.00}. */
        public BigDecimal getPrecioNormal() {
            return variantes.stream()
                    .map(VarianteProductoDTO::getPrecio)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        /** Precio del kit, sumando cada pieza ya rebajada. Ejemplo: {@code 121500.00}. */
        public BigDecimal getPrecioCombo() {
            return variantes.stream()
                    .map(v -> precioPiezaEnCombo(v.getPrecio()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        /** Lo que se ahorra con el kit: precio normal − precio del kit. Ejemplo: {@code 13500.00}. */
        public BigDecimal getAhorro() {
            return getPrecioNormal().subtract(getPrecioCombo());
        }

        /** true si el kit tiene piezas y todas tienen stock. */
        public boolean isDisponible() {
            return !variantes.isEmpty() && variantes.stream().allMatch(v -> v.getStockActual() > 0);
        }

        /** Cuántos kits completos se pueden vender con el stock actual. Ejemplo: {@code 4}. */
        public int getKitsDisponibles() {
            return variantes.stream().mapToInt(VarianteProductoDTO::getStockActual).min().orElse(0);
        }

        public BigDecimal precioPiezaEnCombo(BigDecimal precioNormal) {
            return precioNormal.multiply(getFactorPrecio()).setScale(2, RoundingMode.HALF_UP);
        }

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public List<VarianteProductoDTO> getVariantes() { return variantes; }
        public void setVariantes(List<VarianteProductoDTO> variantes) { this.variantes = variantes; }
        public int getPorcentajeDescuento() { return porcentajeDescuento; }
        public void setPorcentajeDescuento(int porcentajeDescuento) { this.porcentajeDescuento = porcentajeDescuento; }
    }
}
