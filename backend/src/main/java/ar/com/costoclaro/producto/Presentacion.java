package ar.com.costoclaro.producto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import ar.com.costoclaro.costeo.CalculadoraCostos.Redondeo;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Presentación de venta de un producto terminado, por ejemplo "Frasco 454 g" (historia #20). */
@Entity
@Table(name = "presentacion")
public class Presentacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(nullable = false)
    private String nombre;

    /** Cuántas unidades de rendimiento del lote contiene una unidad de esta presentación. */
    @Column(nullable = false)
    private BigDecimal factor = BigDecimal.ONE;

    @Column(nullable = false)
    private int orden;

    @OneToMany(mappedBy = "presentacion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<EnvasePresentacion> envases = new ArrayList<>();

    @Column(name = "costo_envase")
    private BigDecimal costoEnvase;

    @Column(name = "costo_total")
    private BigDecimal costoTotal;

    @Column(name = "precio_sugerido")
    private BigDecimal precioSugerido;

    /** Precio de venta sin IVA vigente. Se fija al guardar la ficha; los recálculos automáticos no lo cambian. */
    @Column(name = "precio_venta")
    private BigDecimal precioVenta;

    // ---------- Precio vigente (copia del último registro de PrecioProducto, historia #22) ----------
    @Column(name = "precio_mayorista")
    private BigDecimal precioMayorista;
    @Column(name = "fecha_precio")
    private LocalDate fechaPrecio;
    @Column(name = "margen_precio")
    private BigDecimal margenPrecio;
    @Column(name = "descuento_mayorista")
    private BigDecimal descuentoMayorista;
    @Enumerated(EnumType.STRING)
    private Redondeo redondeo;

    protected Presentacion() {
    }

    public Presentacion(Producto producto, String nombre, BigDecimal factor, int orden) {
        this.producto = producto;
        this.nombre = nombre;
        this.factor = factor;
        this.orden = orden;
    }

    public Long getId() { return id; }
    public Producto getProducto() { return producto; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public BigDecimal getFactor() { return factor; }
    public void setFactor(BigDecimal factor) { this.factor = factor; }
    public int getOrden() { return orden; }
    public void setOrden(int orden) { this.orden = orden; }
    public List<EnvasePresentacion> getEnvases() { return envases; }
    public BigDecimal getCostoEnvase() { return costoEnvase; }
    public void setCostoEnvase(BigDecimal costoEnvase) { this.costoEnvase = costoEnvase; }
    public BigDecimal getCostoTotal() { return costoTotal; }
    public void setCostoTotal(BigDecimal costoTotal) { this.costoTotal = costoTotal; }
    public BigDecimal getPrecioSugerido() { return precioSugerido; }
    public void setPrecioSugerido(BigDecimal precioSugerido) { this.precioSugerido = precioSugerido; }
    public BigDecimal getPrecioVenta() { return precioVenta; }
    public void setPrecioVenta(BigDecimal precioVenta) { this.precioVenta = precioVenta; }
    public BigDecimal getPrecioMayorista() { return precioMayorista; }
    public LocalDate getFechaPrecio() { return fechaPrecio; }
    public BigDecimal getMargenPrecio() { return margenPrecio; }
    public BigDecimal getDescuentoMayorista() { return descuentoMayorista; }
    public Redondeo getRedondeo() { return redondeo; }

    /** Copia el precio vigente desde el historial (uso exclusivo de PrecioServicio). */
    void aplicarPrecio(PrecioProducto p) {
        this.precioVenta = p.getPrecioMinorista();
        this.precioMayorista = p.getPrecioMayorista();
        this.fechaPrecio = p.getFecha();
        this.margenPrecio = p.getMargen();
        this.descuentoMayorista = p.getDescuentoMayorista();
        this.redondeo = p.getRedondeo();
    }
}
