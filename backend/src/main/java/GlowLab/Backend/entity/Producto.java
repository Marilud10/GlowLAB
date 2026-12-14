package GlowLab.Backend.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Producto (datos compartidos por todos sus tonos) con su ficha: frase, beneficios y modo de uso.
 * Tabla: productos
 */
@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto", nullable = false)
    private Integer idProducto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_marca", nullable = false)
    private Marca marca;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_categoria", nullable = false)
    private Categoria categoria;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @Column(name = "activo", nullable = false)
    private boolean activo;

    @Column(name = "exclusivo", nullable = false)
    private boolean exclusivo;

    @Column(name = "frase", length = 160)
    private String frase;

    @Column(name = "beneficios", length = 600)
    private String beneficios;

    @Column(name = "modo_uso", length = 400)
    private String modoUso;

    @OneToMany(mappedBy = "producto")
    private List<VarianteProducto> variantes = new ArrayList<>();

    public Integer getIdProducto() { return idProducto; }
    public void setIdProducto(Integer idProducto) { this.idProducto = idProducto; }

    public Marca getMarca() { return marca; }
    public void setMarca(Marca marca) { this.marca = marca; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public boolean isExclusivo() { return exclusivo; }
    public void setExclusivo(boolean exclusivo) { this.exclusivo = exclusivo; }

    public String getFrase() { return frase; }
    public void setFrase(String frase) { this.frase = frase; }

    public String getBeneficios() { return beneficios; }
    public void setBeneficios(String beneficios) { this.beneficios = beneficios; }

    public String getModoUso() { return modoUso; }
    public void setModoUso(String modoUso) { this.modoUso = modoUso; }

    public List<VarianteProducto> getVariantes() { return variantes; }
    public void setVariantes(List<VarianteProducto> variantes) { this.variantes = variantes; }
}
