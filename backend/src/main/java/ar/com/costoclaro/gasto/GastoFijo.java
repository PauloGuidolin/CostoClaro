package ar.com.costoclaro.gasto;

import java.math.BigDecimal;

import ar.com.costoclaro.empresa.Empresa;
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

/** Gasto fijo de un mes (historia #14). El período se guarda como texto AAAA-MM. */
@Entity
@Table(name = "gasto_fijo")
public class GastoFijo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(nullable = false, length = 7)
    private String periodo;

    @Column(nullable = false)
    private String concepto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CategoriaGasto categoria;

    @Column(nullable = false)
    private BigDecimal monto;

    protected GastoFijo() {
    }

    public GastoFijo(Empresa empresa, String periodo) {
        this.empresa = empresa;
        this.periodo = periodo;
    }

    public Long getId() { return id; }
    public Empresa getEmpresa() { return empresa; }
    public String getPeriodo() { return periodo; }
    public String getConcepto() { return concepto; }
    public void setConcepto(String concepto) { this.concepto = concepto; }
    public CategoriaGasto getCategoria() { return categoria; }
    public void setCategoria(CategoriaGasto categoria) { this.categoria = categoria; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
}
