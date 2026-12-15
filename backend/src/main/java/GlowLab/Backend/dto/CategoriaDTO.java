package GlowLab.Backend.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;

/**
 * Categoría del catálogo (Labios, Ojos, Rostro…).
 * <p>
 * <b>Salida</b> de GET /api/categorias y de las operaciones de categorías del admin. No se valida: lo arma el servidor a partir de la base de datos.
 * El record {@link Datos} es la <b>entrada</b> para crear o editar una categoría.
 */
public class CategoriaDTO {

    /** Identificador de la categoría. Ejemplo: {@code 1}. */
    private int idCategoria;
    /** Nombre visible. Ejemplo: {@code "Labios"}. */
    private String nombre;
    /** Clave del ícono SVG que se muestra: labial, brocha, ojo, gota, esmalte, estrella… Ejemplo: {@code "labial"}. */
    private String icono;
    /** Letras del código automático de sus tonos (GL-UNA-01, GL-UNA-02...). Ejemplo: {@code "UNA"}. */
    private String prefijo;
    /** Cuántos productos tiene la categoría. Ejemplo: {@code 6}. */
    private int totalProductos;

    public CategoriaDTO() {
    }

    public CategoriaDTO(int idCategoria, String nombre, String icono, String prefijo, int totalProductos) {
        this.idCategoria = idCategoria;
        this.nombre = nombre;
        this.icono = icono;
        this.prefijo = prefijo;
        this.totalProductos = totalProductos;
    }

    /** Usado por la consulta JPQL con COUNT (que devuelve Long). */
    public CategoriaDTO(Integer idCategoria, String nombre, String icono, String prefijo, Long totalProductos) {
        this(idCategoria, nombre, icono, prefijo, totalProductos == null ? 0 : totalProductos.intValue());
    }

    public int getIdCategoria() { return idCategoria; }
    public void setIdCategoria(int idCategoria) { this.idCategoria = idCategoria; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getIcono() { return icono; }
    public void setIcono(String icono) { this.icono = icono; }
    public String getPrefijo() { return prefijo; }
    public void setPrefijo(String prefijo) { this.prefijo = prefijo; }
    public int getTotalProductos() { return totalProductos; }
    public void setTotalProductos(int totalProductos) { this.totalProductos = totalProductos; }

    // ---- Datos que llegan o salen con este recurso
    // Las anotaciones de Jakarta Validation solo revisan FORMATO/ENTRADA (obligatorio, longitud, patrón, rango).
    // Si fallan, el controller ni siquiera llama al service y se responde 400 Bad Request con un
    // ValidationProblemDetail (errors: campo -> mensajes). Las REGLAS DE NEGOCIO (existencia, duplicados,
    // estados, stock, plazos) se validan en el service y responden 404 / 409 / 422.

    /**
     * <b>Entrada</b> para crear (POST /api/admin/categorias) o editar (PUT /api/admin/categorias/{id}) una categoría.
     * Requiere Bearer de ADMIN.
     *
     * @param nombre Nombre. Obligatorio, máx. 60 caracteres. Que no exista otra igual es regla de negocio (409).
     *               Ejemplo: {@code "Fragancias"}.
     * @param icono   Clave del ícono (opcional; si no es uno disponible se usa {@code "estrella"}). Ejemplo: {@code "perfume"}.
     * @param prefijo Letras del código automático (opcional, 2 a 5 letras A-Z). Si no llega, se saca del nombre:
     *                "Uñas" → {@code "UNA"}. Que no lo use otra categoría es regla de negocio (409). Ejemplo: {@code "FRA"}.
     */
    public record Datos(
            @NotBlank(message = "Escribe el nombre de la categoría.")
            @Size(max = 60, message = "Máximo 60 caracteres.") String nombre,
            String icono,
            @Pattern(regexp = "^$|^[A-Za-z]{2,5}$", message = "El prefijo debe tener de 2 a 5 letras, sin tildes ni números.")
            String prefijo) {

        /** Para crear o editar sin escribir prefijo (se calcula solo). */
        public Datos(String nombre, String icono) {
            this(nombre, icono, null);
        }
    }

    /**
     * <b>Salida</b> de GET /api/admin/categorias/siguiente-codigo: el código que recibirá el próximo tono de la categoría.
     * Es una vista previa: el número definitivo se asigna al guardar.
     *
     * @param categoria Categoría consultada. Ejemplo: {@code "Uñas"}.
     * @param codigo    Próximo código. Ejemplo: {@code "GL-UNA-01"}.
     */
    public record SiguienteCodigo(String categoria, String codigo) { }
}
