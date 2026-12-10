package ar.com.costoclaro.intervencion;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Historia #32: asistencia técnica que un asesor del INTI realiza en una empresa. */
@Entity
@Table(name = "intervencion")
public class Intervencion {

    public enum Tipo {
        PROCESO("Mejora de proceso (Kaizen)"), ENERGIA("Eficiencia energética"), COSTOS("Costos"), CALIDAD("Calidad"), OTRO("Otro");

        private final String descripcion;

        Tipo(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    /** El estado sale de las fechas: no se guarda. */
    public enum Estado { PLANIFICADA, EN_CURSO, FINALIZADA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "asesor_id", nullable = false)
    private Long asesorId;

    @Column(nullable = false)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tipo tipo;

    private String descripcion;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDate fechaFin;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta = LocalDateTime.now();

    protected Intervencion() {
    }

    public Intervencion(Long empresaId, Long asesorId) {
        this.empresaId = empresaId;
        this.asesorId = asesorId;
    }

    public Estado estado() {
        LocalDate hoy = LocalDate.now();
        if (hoy.isBefore(fechaInicio)) return Estado.PLANIFICADA;
        if (hoy.isAfter(fechaFin)) return Estado.FINALIZADA;
        return Estado.EN_CURSO;
    }

    public Long getId() { return id; }
    public Long getEmpresaId() { return empresaId; }
    public Long getAsesorId() { return asesorId; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public LocalDateTime getFechaAlta() { return fechaAlta; }
}
