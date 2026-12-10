package ar.com.costoclaro.producto;

import java.math.BigDecimal;

import ar.com.costoclaro.manoobra.Puesto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Horas de un puesto de trabajo dedicadas a cada lote (historia #19). */
@Entity
@Table(name = "mano_obra_receta")
public class ManoObraReceta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "puesto_id", nullable = false)
    private Puesto puesto;

    @Column(nullable = false)
    private BigDecimal horas;

    protected ManoObraReceta() {
    }

    public ManoObraReceta(Producto producto, Puesto puesto, BigDecimal horas) {
        this.producto = producto;
        this.puesto = puesto;
        this.horas = horas;
    }

    public Long getId() { return id; }
    public Producto getProducto() { return producto; }
    public Puesto getPuesto() { return puesto; }
    public BigDecimal getHoras() { return horas; }
}
