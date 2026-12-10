package ar.com.costoclaro.unidad;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Unidad de medida común a todas las empresas (la administra el administrador del sistema). */
@Entity
@Table(name = "unidad_medida")
public class UnidadMedida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String simbolo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Magnitud magnitud;

    /** Cuántas unidades base equivale 1 de esta unidad (ej. gramo = 0,001 kg). */
    @Column(nullable = false)
    private BigDecimal factor;

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getSimbolo() { return simbolo; }
    public void setSimbolo(String simbolo) { this.simbolo = simbolo; }
    public Magnitud getMagnitud() { return magnitud; }
    public void setMagnitud(Magnitud magnitud) { this.magnitud = magnitud; }
    public BigDecimal getFactor() { return factor; }
    public void setFactor(BigDecimal factor) { this.factor = factor; }
}
