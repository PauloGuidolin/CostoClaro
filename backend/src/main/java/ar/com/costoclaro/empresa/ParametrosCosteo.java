package ar.com.costoclaro.empresa;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** Parámetros generales que usa el motor de costeo de cada empresa. */
@Entity
@Table(name = "parametros_costeo")
public class ParametrosCosteo {

    public enum CriterioProrrateo { HORAS_MO, UNIDADES_PRODUCIDAS }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false, unique = true)
    private Empresa empresa;

    @Column(name = "precio_kwh", nullable = false)
    private BigDecimal precioKwh = BigDecimal.ZERO;

    @Column(name = "precio_m3_gas", nullable = false)
    private BigDecimal precioM3Gas = BigDecimal.ZERO;

    @Column(name = "iva_defecto", nullable = false)
    private BigDecimal ivaDefecto = new BigDecimal("21");

    @Column(name = "margen_minimo", nullable = false)
    private BigDecimal margenMinimo = new BigDecimal("20");

    @Column(name = "horas_mo_mes", nullable = false)
    private BigDecimal horasMoMes = new BigDecimal("160");

    @Column(name = "dias_desactualizado", nullable = false)
    private int diasDesactualizado = 60;

    @Enumerated(EnumType.STRING)
    @Column(name = "criterio_prorrateo", nullable = false)
    private CriterioProrrateo criterioProrrateo = CriterioProrrateo.HORAS_MO;

    protected ParametrosCosteo() {
    }

    public ParametrosCosteo(Empresa empresa) {
        this.empresa = empresa;
    }

    public Long getId() { return id; }
    public Empresa getEmpresa() { return empresa; }
    public BigDecimal getPrecioKwh() { return precioKwh; }
    public void setPrecioKwh(BigDecimal precioKwh) { this.precioKwh = precioKwh; }
    public BigDecimal getPrecioM3Gas() { return precioM3Gas; }
    public void setPrecioM3Gas(BigDecimal precioM3Gas) { this.precioM3Gas = precioM3Gas; }
    public BigDecimal getIvaDefecto() { return ivaDefecto; }
    public void setIvaDefecto(BigDecimal ivaDefecto) { this.ivaDefecto = ivaDefecto; }
    public BigDecimal getMargenMinimo() { return margenMinimo; }
    public void setMargenMinimo(BigDecimal margenMinimo) { this.margenMinimo = margenMinimo; }
    public BigDecimal getHorasMoMes() { return horasMoMes; }
    public void setHorasMoMes(BigDecimal horasMoMes) { this.horasMoMes = horasMoMes; }
    public int getDiasDesactualizado() { return diasDesactualizado; }
    public void setDiasDesactualizado(int diasDesactualizado) { this.diasDesactualizado = diasDesactualizado; }
    public CriterioProrrateo getCriterioProrrateo() { return criterioProrrateo; }
    public void setCriterioProrrateo(CriterioProrrateo criterioProrrateo) { this.criterioProrrateo = criterioProrrateo; }
}
