package ar.com.costoclaro.sectorial;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Historia #30, criterio 8: indicadores guardados de un mes y rubro (JSON con datos solo agregados). */
@Entity
@Table(name = "indicador_sectorial")
public class IndicadorSectorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String periodo;

    @Column(nullable = false)
    private String rubro;

    @Column(nullable = false)
    private String datos;

    @Column(name = "fecha_calculo", nullable = false)
    private LocalDateTime fechaCalculo;

    protected IndicadorSectorial() {
    }

    public IndicadorSectorial(String periodo, String rubro) {
        this.periodo = periodo;
        this.rubro = rubro;
    }

    public void guardar(String datos) {
        this.datos = datos;
        this.fechaCalculo = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getPeriodo() { return periodo; }
    public String getRubro() { return rubro; }
    public String getDatos() { return datos; }
    public LocalDateTime getFechaCalculo() { return fechaCalculo; }
}
