package ar.com.costoclaro.producto;

import java.math.BigDecimal;

import ar.com.costoclaro.insumo.Insumo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Envase o embalaje que usa cada unidad de una presentación (historia #20, criterio 2). */
@Entity
@Table(name = "envase_presentacion")
public class EnvasePresentacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "presentacion_id", nullable = false)
    private Presentacion presentacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "envase_id", nullable = false)
    private Insumo envase;

    @Column(nullable = false)
    private BigDecimal cantidad;

    protected EnvasePresentacion() {
    }

    public EnvasePresentacion(Presentacion presentacion, Insumo envase, BigDecimal cantidad) {
        this.presentacion = presentacion;
        this.envase = envase;
        this.cantidad = cantidad;
    }

    public Long getId() { return id; }
    public Presentacion getPresentacion() { return presentacion; }
    public Insumo getEnvase() { return envase; }
    public BigDecimal getCantidad() { return cantidad; }
}
