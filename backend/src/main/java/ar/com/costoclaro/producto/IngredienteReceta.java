package ar.com.costoclaro.producto;

import java.math.BigDecimal;

import ar.com.costoclaro.insumo.Insumo;
import ar.com.costoclaro.unidad.UnidadMedida;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Ingrediente de una receta: un insumo o un producto semielaborado (historia #18). */
@Entity
@Table(name = "ingrediente_receta")
public class IngredienteReceta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "insumo_id")
    private Insumo insumo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semielaborado_id")
    private Producto semielaborado;

    /** Cantidad convertida a la unidad de uso del insumo o semielaborado. */
    @Column(nullable = false)
    private BigDecimal cantidad;

    @Column(name = "cantidad_ingresada", nullable = false)
    private BigDecimal cantidadIngresada;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidad_ingresada_id", nullable = false)
    private UnidadMedida unidadIngresada;

    @Column(nullable = false)
    private int orden;

    protected IngredienteReceta() {
    }

    public IngredienteReceta(Producto producto, Insumo insumo, Producto semielaborado, BigDecimal cantidad,
                             BigDecimal cantidadIngresada, UnidadMedida unidadIngresada, int orden) {
        this.producto = producto;
        this.insumo = insumo;
        this.semielaborado = semielaborado;
        this.cantidad = cantidad;
        this.cantidadIngresada = cantidadIngresada;
        this.unidadIngresada = unidadIngresada;
        this.orden = orden;
    }

    public Long getId() { return id; }
    public Producto getProducto() { return producto; }
    public Insumo getInsumo() { return insumo; }
    public Producto getSemielaborado() { return semielaborado; }
    public BigDecimal getCantidad() { return cantidad; }
    public BigDecimal getCantidadIngresada() { return cantidadIngresada; }
    public UnidadMedida getUnidadIngresada() { return unidadIngresada; }
    public int getOrden() { return orden; }
}
