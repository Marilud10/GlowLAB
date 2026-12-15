package GlowLab.Backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Marca de los productos (GlowLab Studio, Velours Paris…).
 * <p>
 * <b>Salida</b> de GET /api/admin/marcas y de las operaciones de marcas del admin. No se valida: lo arma el servidor a partir de la base de datos.
 * El record {@link Datos} es la <b>entrada</b> para crear o editar una marca.
 */
public class MarcaDTO {

    /** Identificador de la marca. Ejemplo: {@code 2}. */
    private int idMarca;
    /** Nombre visible. Ejemplo: {@code "Velours Paris"}. */
    private String nombre;
    /** Cuántos productos tiene la marca (visibles u ocultos). Ejemplo: {@code 4}. */
    private int totalProductos;

    public MarcaDTO() {
    }

    public MarcaDTO(int idMarca, String nombre, int totalProductos) {
        this.idMarca = idMarca;
        this.nombre = nombre;
        this.totalProductos = totalProductos;
    }

    /** Usado por la consulta JPQL con COUNT (que devuelve Long). */
    public MarcaDTO(Integer idMarca, String nombre, Long totalProductos) {
        this(idMarca, nombre, totalProductos == null ? 0 : totalProductos.intValue());
    }

    public int getIdMarca() { return idMarca; }
    public void setIdMarca(int idMarca) { this.idMarca = idMarca; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public int getTotalProductos() { return totalProductos; }
    public void setTotalProductos(int totalProductos) { this.totalProductos = totalProductos; }

    // ---- Datos que llegan con este recurso
    // Las anotaciones de Jakarta Validation solo revisan FORMATO/ENTRADA (obligatorio, longitud).
    // Si fallan, se responde 400 Bad Request con un ValidationProblemDetail. Las REGLAS DE NEGOCIO
    // (existencia, duplicados, marca con productos) se validan en el service y responden 404 / 409.

    /**
     * <b>Entrada</b> para crear (POST /api/admin/marcas) o editar (PUT /api/admin/marcas/{id}) una marca.
     * Requiere Bearer de ADMIN.
     *
     * @param nombre Nombre. Obligatorio, máx. 60 caracteres. Que no exista otra igual es regla de negocio (409).
     *               Ejemplo: {@code "Nails & Co"}.
     */
    public record Datos(
            @NotBlank(message = "Escribe el nombre de la marca.")
            @Size(max = 60, message = "Máximo 60 caracteres.") String nombre) { }
}
