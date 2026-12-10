package ar.com.costoclaro.alerta;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Margen promedio de la empresa en un mes, para comparar contra el mes anterior en el panel (historia #24, criterio 1). */
@Entity
@Table(name = "margen_mensual")
public class MargenMensual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(nullable = false)
    private String periodo;

    @Column(name = "margen_promedio", nullable = false)
    private BigDecimal margenPromedio;

    protected MargenMensual() {
    }

    public MargenMensual(Long empresaId, String periodo, BigDecimal margenPromedio) {
        this.empresaId = empresaId;
        this.periodo = periodo;
        this.margenPromedio = margenPromedio;
    }

    public String getPeriodo() { return periodo; }
    public BigDecimal getMargenPromedio() { return margenPromedio; }
    public void setMargenPromedio(BigDecimal margenPromedio) { this.margenPromedio = margenPromedio; }
}
