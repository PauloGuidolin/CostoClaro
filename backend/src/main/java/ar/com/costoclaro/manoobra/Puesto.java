package ar.com.costoclaro.manoobra;

import java.math.BigDecimal;

import ar.com.costoclaro.empresa.Empresa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Puesto de trabajo con su costo por hora (historia #13). */
@Entity
@Table(name = "puesto")
public class Puesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(nullable = false)
    private String nombre;

    /** true = el usuario cargó solo el costo hora, sin informar sueldo. */
    @Column(name = "costo_directo", nullable = false)
    private boolean costoDirecto;

    @Column(name = "sueldo_bruto")
    private BigDecimal sueldoBruto;

    @Column(name = "cargas_sociales")
    private BigDecimal cargasSociales;

    @Column(name = "horas_mensuales")
    private BigDecimal horasMensuales;

    @Column(name = "costo_hora", nullable = false)
    private BigDecimal costoHora;

    @Column(nullable = false)
    private boolean activo = true;

    protected Puesto() {
    }

    public Puesto(Empresa empresa) {
        this.empresa = empresa;
    }

    public Long getId() { return id; }
    public Empresa getEmpresa() { return empresa; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public boolean isCostoDirecto() { return costoDirecto; }
    public void setCostoDirecto(boolean costoDirecto) { this.costoDirecto = costoDirecto; }
    public BigDecimal getSueldoBruto() { return sueldoBruto; }
    public void setSueldoBruto(BigDecimal sueldoBruto) { this.sueldoBruto = sueldoBruto; }
    public BigDecimal getCargasSociales() { return cargasSociales; }
    public void setCargasSociales(BigDecimal cargasSociales) { this.cargasSociales = cargasSociales; }
    public BigDecimal getHorasMensuales() { return horasMensuales; }
    public void setHorasMensuales(BigDecimal horasMensuales) { this.horasMensuales = horasMensuales; }
    public BigDecimal getCostoHora() { return costoHora; }
    public void setCostoHora(BigDecimal costoHora) { this.costoHora = costoHora; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
