package ar.com.costoclaro.producto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import ar.com.costoclaro.costeo.CalculadoraCostos.Redondeo;
import ar.com.costoclaro.usuario.Usuario;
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
 * Registro inmutable del historial de precios de venta de una presentación (historia #22, criterio 6).
 * Nunca se modifica: cada precio vigente nuevo es un registro nuevo con su fecha.
 */
@Entity
@Table(name = "precio_producto")
public class PrecioProducto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "presentacion_id", nullable = false)
    private Presentacion presentacion;

    @Column(name = "costo_total", nullable = false)
    private BigDecimal costoTotal;

    @Column(nullable = false)
    private BigDecimal margen;

    @Column(name = "descuento_mayorista", nullable = false)
    private BigDecimal descuentoMayorista;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Redondeo redondeo;

    @Column(name = "precio_minorista", nullable = false)
    private BigDecimal precioMinorista;

    @Column(name = "precio_mayorista", nullable = false)
    private BigDecimal precioMayorista;

    @Column(nullable = false)
    private BigDecimal iva;

    @Column(nullable = false)
    private LocalDate fecha;

    /** Null cuando lo registró el sistema (primer precio al guardar la ficha técnica). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    protected PrecioProducto() {
    }

    public PrecioProducto(Presentacion presentacion, BigDecimal costoTotal, BigDecimal margen, BigDecimal descuentoMayorista,
                          Redondeo redondeo, BigDecimal precioMinorista, BigDecimal precioMayorista, BigDecimal iva,
                          LocalDate fecha, Usuario usuario) {
        this.presentacion = presentacion;
        this.costoTotal = costoTotal;
        this.margen = margen;
        this.descuentoMayorista = descuentoMayorista;
        this.redondeo = redondeo;
        this.precioMinorista = precioMinorista;
        this.precioMayorista = precioMayorista;
        this.iva = iva;
        this.fecha = fecha;
        this.usuario = usuario;
    }

    public Long getId() { return id; }
    public Presentacion getPresentacion() { return presentacion; }
    public BigDecimal getCostoTotal() { return costoTotal; }
    public BigDecimal getMargen() { return margen; }
    public BigDecimal getDescuentoMayorista() { return descuentoMayorista; }
    public Redondeo getRedondeo() { return redondeo; }
    public BigDecimal getPrecioMinorista() { return precioMinorista; }
    public BigDecimal getPrecioMayorista() { return precioMayorista; }
    public BigDecimal getIva() { return iva; }
    public LocalDate getFecha() { return fecha; }
    public Usuario getUsuario() { return usuario; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
}
