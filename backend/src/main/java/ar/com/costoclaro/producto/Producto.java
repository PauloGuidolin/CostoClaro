package ar.com.costoclaro.producto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import ar.com.costoclaro.categoria.CategoriaProducto;
import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.unidad.UnidadMedida;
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

/**
 * Producto con su ficha técnica (historias #16 a #20). Los campos de costo son el último resultado del motor de
 * costeo; solo los escribe {@code CosteoServicio}.
 */
@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private CategoriaProducto categoria;

    @Column(nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoProducto tipo;

    private String codigo;

    @Column(nullable = false)
    private BigDecimal rendimiento;

    @Column(name = "unidad_rendimiento", nullable = false)
    private String unidadRendimiento;

    /** Unidad de medida del rendimiento; obligatoria en semielaborados para poder usarlos como ingrediente. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidad_id")
    private UnidadMedida unidad;

    @Column(name = "merma_proceso", nullable = false)
    private BigDecimal mermaProceso = BigDecimal.ZERO;

    private String descripcion;

    @Column(nullable = false)
    private BigDecimal kwh = BigDecimal.ZERO;

    @Column(name = "gas_m3", nullable = false)
    private BigDecimal gasM3 = BigDecimal.ZERO;

    /** Historias #30 y #31: tipo de producto común al sector (opcional), para comparar mermas entre empresas. */
    @Column(name = "producto_tipo_id")
    private Long productoTipoId;

    /** Historia #32, criterio 4: unidades por año de la presentación principal que informa la empresa. */
    @Column(name = "volumen_anual")
    private Integer volumenAnual;

    private BigDecimal margen;

    private BigDecimal iva;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoProducto estado = EstadoProducto.BORRADOR;

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden, id")
    private List<IngredienteReceta> ingredientes = new ArrayList<>();

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ManoObraReceta> manoObra = new ArrayList<>();

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden, id")
    private List<Presentacion> presentaciones = new ArrayList<>();

    // ---------- Resultados del costeo ----------
    @Column(name = "costo_materia_prima")
    private BigDecimal costoMateriaPrima;
    @Column(name = "costo_mano_obra")
    private BigDecimal costoManoObra;
    @Column(name = "costo_energia")
    private BigDecimal costoEnergia;
    @Column(name = "costo_directo_lote")
    private BigDecimal costoDirectoLote;
    @Column(name = "unidades_utiles")
    private Integer unidadesUtiles;
    @Column(name = "costo_directo_unitario")
    private BigDecimal costoDirectoUnitario;
    @Column(name = "costo_indirecto_unitario")
    private BigDecimal costoIndirectoUnitario;
    /** Costo por unidad de rendimiento, sin envase (directo + indirecto). */
    @Column(name = "costo_unitario")
    private BigDecimal costoUnitario;
    @Column(name = "fecha_calculo")
    private LocalDateTime fechaCalculo;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta = LocalDateTime.now();

    protected Producto() {
    }

    public Producto(Empresa empresa) {
        this.empresa = empresa;
    }

    /** Guarda el resultado del motor de costeo (uso exclusivo de CosteoServicio). */
    void aplicarCosteo(BigDecimal mp, BigDecimal mo, BigDecimal energia, BigDecimal directoLote, Integer unidades,
                       BigDecimal directoU, BigDecimal indirectoU, BigDecimal costoU) {
        this.costoMateriaPrima = mp;
        this.costoManoObra = mo;
        this.costoEnergia = energia;
        this.costoDirectoLote = directoLote;
        this.unidadesUtiles = unidades;
        this.costoDirectoUnitario = directoU;
        this.costoIndirectoUnitario = indirectoU;
        this.costoUnitario = costoU;
        this.fechaCalculo = LocalDateTime.now();
    }

    public boolean esSemielaborado() { return tipo == TipoProducto.SEMIELABORADO; }

    public Long getId() { return id; }
    public Empresa getEmpresa() { return empresa; }
    public CategoriaProducto getCategoria() { return categoria; }
    public void setCategoria(CategoriaProducto categoria) { this.categoria = categoria; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public TipoProducto getTipo() { return tipo; }
    public void setTipo(TipoProducto tipo) { this.tipo = tipo; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public BigDecimal getRendimiento() { return rendimiento; }
    public void setRendimiento(BigDecimal rendimiento) { this.rendimiento = rendimiento; }
    public String getUnidadRendimiento() { return unidadRendimiento; }
    public void setUnidadRendimiento(String unidadRendimiento) { this.unidadRendimiento = unidadRendimiento; }
    public UnidadMedida getUnidad() { return unidad; }
    public void setUnidad(UnidadMedida unidad) { this.unidad = unidad; }
    public BigDecimal getMermaProceso() { return mermaProceso; }
    public void setMermaProceso(BigDecimal mermaProceso) { this.mermaProceso = mermaProceso; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public BigDecimal getKwh() { return kwh; }
    public void setKwh(BigDecimal kwh) { this.kwh = kwh; }
    public Long getProductoTipoId() { return productoTipoId; }
    public void setProductoTipoId(Long productoTipoId) { this.productoTipoId = productoTipoId; }
    public Integer getVolumenAnual() { return volumenAnual; }
    public void setVolumenAnual(Integer volumenAnual) { this.volumenAnual = volumenAnual; }
    public BigDecimal getGasM3() { return gasM3; }
    public void setGasM3(BigDecimal gasM3) { this.gasM3 = gasM3; }
    public BigDecimal getMargen() { return margen; }
    public void setMargen(BigDecimal margen) { this.margen = margen; }
    public BigDecimal getIva() { return iva; }
    public void setIva(BigDecimal iva) { this.iva = iva; }
    public EstadoProducto getEstado() { return estado; }
    public void setEstado(EstadoProducto estado) { this.estado = estado; }
    public List<IngredienteReceta> getIngredientes() { return ingredientes; }
    public List<ManoObraReceta> getManoObra() { return manoObra; }
    public List<Presentacion> getPresentaciones() { return presentaciones; }
    public BigDecimal getCostoMateriaPrima() { return costoMateriaPrima; }
    public BigDecimal getCostoManoObra() { return costoManoObra; }
    public BigDecimal getCostoEnergia() { return costoEnergia; }
    public BigDecimal getCostoDirectoLote() { return costoDirectoLote; }
    public Integer getUnidadesUtiles() { return unidadesUtiles; }
    public BigDecimal getCostoDirectoUnitario() { return costoDirectoUnitario; }
    public BigDecimal getCostoIndirectoUnitario() { return costoIndirectoUnitario; }
    public BigDecimal getCostoUnitario() { return costoUnitario; }
    public LocalDateTime getFechaCalculo() { return fechaCalculo; }
    public LocalDateTime getFechaAlta() { return fechaAlta; }
}
