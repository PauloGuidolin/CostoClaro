package ar.com.costoclaro.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import ar.com.costoclaro.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Registro del historial de precios de un insumo o envase (historia #10). Nunca se modifica ni se borra. */
@Entity
@Table(name = "precio_insumo")
public class PrecioInsumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "insumo_id", nullable = false)
    private Insumo insumo;

    @Column(name = "precio_compra", nullable = false, updatable = false)
    private BigDecimal precioCompra;

    /** Precio por unidad de uso: precio de compra ÷ cantidad por compra. */
    @Column(name = "precio_unitario", nullable = false, updatable = false)
    private BigDecimal precioUnitario;

    @Column(nullable = false, updatable = false)
    private LocalDate fecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", updatable = false)
    private Usuario usuario;

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    protected PrecioInsumo() {
    }

    public PrecioInsumo(Insumo insumo, BigDecimal precioCompra, BigDecimal precioUnitario, LocalDate fecha, Usuario usuario) {
        this.insumo = insumo;
        this.precioCompra = precioCompra;
        this.precioUnitario = precioUnitario;
        this.fecha = fecha;
        this.usuario = usuario;
    }

    public Long getId() { return id; }
    public Insumo getInsumo() { return insumo; }
    public BigDecimal getPrecioCompra() { return precioCompra; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public LocalDate getFecha() { return fecha; }
    public Usuario getUsuario() { return usuario; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
}
