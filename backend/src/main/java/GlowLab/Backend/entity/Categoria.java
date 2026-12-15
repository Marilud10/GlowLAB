package GlowLab.Backend.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Categoría del catálogo (Labios, Rostro, ...) con su ícono.
 * Tabla: categorias
 */
@Entity
@Table(name = "categorias")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria", nullable = false)
    private Integer idCategoria;

    @Column(name = "nombre", nullable = false, length = 60)
    private String nombre;

    @Column(name = "icono", nullable = false, length = 30, columnDefinition = "VARCHAR(30) NOT NULL DEFAULT 'estrella'")
    private String icono;

    /**
     * Letras del código automático de los tonos de esta categoría: "UNA" → GL-UNA-01, GL-UNA-02...
     * Se genera del nombre al crear la categoría (sin tildes ni ñ) y el admin lo puede cambiar.
     */
    @Column(name = "prefijo", length = 5)
    private String prefijo;

    /**
     * Último número de código usado en esta categoría (el "autoincrement" del código).
     * Se sube con un UPDATE ... SET ultimo_codigo = ultimo_codigo + 1 en la base de datos,
     * así dos admins guardando a la vez nunca reciben el mismo número.
     */
    @Column(name = "ultimo_codigo", nullable = false, columnDefinition = "INT NOT NULL DEFAULT 0")
    private int ultimoCodigo;

    @OneToMany(mappedBy = "categoria")
    private List<Producto> productos = new ArrayList<>();

    public Integer getIdCategoria() { return idCategoria; }
    public void setIdCategoria(Integer idCategoria) { this.idCategoria = idCategoria; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getIcono() { return icono; }
    public void setIcono(String icono) { this.icono = icono; }

    public String getPrefijo() { return prefijo; }
    public void setPrefijo(String prefijo) { this.prefijo = prefijo; }

    public int getUltimoCodigo() { return ultimoCodigo; }
    public void setUltimoCodigo(int ultimoCodigo) { this.ultimoCodigo = ultimoCodigo; }

    public List<Producto> getProductos() { return productos; }
    public void setProductos(List<Producto> productos) { this.productos = productos; }
}
