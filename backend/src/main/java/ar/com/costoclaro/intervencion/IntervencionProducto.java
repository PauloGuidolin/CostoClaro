package ar.com.costoclaro.intervencion;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Historia #32, criterio 2: línea de base de un producto involucrado (presentación principal) a la fecha de inicio. */
@Entity
@Table(name = "intervencion_producto")
public class IntervencionProducto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "intervencion_id", nullable = false)
    private Long intervencionId;

    @Column(name = "producto_id", nullable = false)
    private Long productoId;

    @Column(name = "presentacion_id")
    private Long presentacionId;

    @Column(name = "costo_base")
    private BigDecimal costoBase;

    @Column(name = "merma_base")
    private BigDecimal mermaBase;

    @Column(name = "kwh_base")
    private BigDecimal kwhBase;

    @Column(name = "margen_base")
    private BigDecimal margenBase;

    protected IntervencionProducto() {
    }

    public IntervencionProducto(Long intervencionId, Long productoId) {
        this.intervencionId = intervencionId;
        this.productoId = productoId;
    }

    public void lineaDeBase(Long presentacionId, BigDecimal costo, BigDecimal merma, BigDecimal kwh, BigDecimal margen) {
        this.presentacionId = presentacionId;
        this.costoBase = costo;
        this.mermaBase = merma;
        this.kwhBase = kwh;
        this.margenBase = margen;
    }

    public Long getId() { return id; }
    public Long getIntervencionId() { return intervencionId; }
    public Long getProductoId() { return productoId; }
    public Long getPresentacionId() { return presentacionId; }
    public BigDecimal getCostoBase() { return costoBase; }
    public BigDecimal getMermaBase() { return mermaBase; }
    public BigDecimal getKwhBase() { return kwhBase; }
    public BigDecimal getMargenBase() { return margenBase; }
}
