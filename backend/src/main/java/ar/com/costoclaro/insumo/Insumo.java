package ar.com.costoclaro.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.unidad.UnidadMedida;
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
import jakarta.persistence.Table;

/**
 * Insumo o envase de una empresa. Los campos de precio son una copia del registro vigente del historial
 * ({@link PrecioInsumo}); solo los modifica {@code InsumoServicio} al registrar un precio nuevo.
 */
@Entity
@Table(name = "insumo")
public class Insumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoInsumo tipo;

    @Column(nullable = false)
    private String nombre;

    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_envase")
    private TipoEnvase tipoEnvase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidad_id", nullable = false)
    private UnidadMedida unidad;

    @Column(name = "unidad_compra")
    private String unidadCompra;

    @Column(name = "cantidad_por_compra", nullable = false)
    private BigDecimal cantidadPorCompra = BigDecimal.ONE;

    @Column(nullable = false)
    private BigDecimal merma = BigDecimal.ZERO;

    private String proveedor;

    @Column(name = "precio_compra", nullable = false)
    private BigDecimal precioCompra;

    @Column(name = "precio_unitario", nullable = false)
    private BigDecimal precioUnitario;

    @Column(name = "fecha_precio", nullable = false)
    private LocalDate fechaPrecio;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta = LocalDateTime.now();

    protected Insumo() {
    }

    public Insumo(Empresa empresa, TipoInsumo tipo) {
        this.empresa = empresa;
        this.tipo = tipo;
    }

    /** Copia como vigente el precio indicado (uso exclusivo del servicio al registrar historial). */
    void aplicarPrecio(PrecioInsumo p) {
        this.precioCompra = p.getPrecioCompra();
        this.precioUnitario = p.getPrecioUnitario();
        this.fechaPrecio = p.getFecha();
    }

    public Long getId() { return id; }
    public Empresa getEmpresa() { return empresa; }
    public TipoInsumo getTipo() { return tipo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public TipoEnvase getTipoEnvase() { return tipoEnvase; }
    public void setTipoEnvase(TipoEnvase tipoEnvase) { this.tipoEnvase = tipoEnvase; }
    public UnidadMedida getUnidad() { return unidad; }
    public void setUnidad(UnidadMedida unidad) { this.unidad = unidad; }
    public String getUnidadCompra() { return unidadCompra; }
    public void setUnidadCompra(String unidadCompra) { this.unidadCompra = unidadCompra; }
    public BigDecimal getCantidadPorCompra() { return cantidadPorCompra; }
    public void setCantidadPorCompra(BigDecimal cantidadPorCompra) { this.cantidadPorCompra = cantidadPorCompra; }
    public BigDecimal getMerma() { return merma; }
    public void setMerma(BigDecimal merma) { this.merma = merma; }
    public String getProveedor() { return proveedor; }
    public void setProveedor(String proveedor) { this.proveedor = proveedor; }
    public BigDecimal getPrecioCompra() { return precioCompra; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public LocalDate getFechaPrecio() { return fechaPrecio; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public LocalDateTime getFechaAlta() { return fechaAlta; }
}
