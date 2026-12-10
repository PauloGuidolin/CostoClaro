package ar.com.costoclaro.asesoramiento;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Historia #29: observación que un asesor le deja a una empresa. */
@Entity
@Table(name = "observacion")
public class Observacion {

    public enum Tema {
        COSTOS("Costos"), PROCESO("Proceso y mermas"), ENERGIA("Energía"), CALIDAD("Calidad"), OTRO("Otro");

        private final String descripcion;

        Tema(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    public enum Estado { ABIERTA, ATENDIDA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "asesor_id", nullable = false)
    private Long asesorId;

    /** {@code null} = observación general. */
    @Column(name = "producto_id")
    private Long productoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tema tema;

    @Column(nullable = false, length = 2000)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado = Estado.ABIERTA;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "fecha_atencion")
    private LocalDateTime fechaAtencion;

    protected Observacion() {
    }

    public Observacion(Long empresaId, Long asesorId, Long productoId, Tema tema, String texto) {
        this.empresaId = empresaId;
        this.asesorId = asesorId;
        this.productoId = productoId;
        this.tema = tema;
        this.texto = texto;
    }

    public void atender() {
        estado = Estado.ATENDIDA;
        fechaAtencion = LocalDateTime.now();
    }

    public void reabrir() {
        estado = Estado.ABIERTA;
        fechaAtencion = null;
    }

    public Long getId() { return id; }
    public Long getEmpresaId() { return empresaId; }
    public Long getAsesorId() { return asesorId; }
    public Long getProductoId() { return productoId; }
    public Tema getTema() { return tema; }
    public String getTexto() { return texto; }
    public Estado getEstado() { return estado; }
    public LocalDateTime getFecha() { return fecha; }
    public LocalDateTime getFechaAtencion() { return fechaAtencion; }
}
