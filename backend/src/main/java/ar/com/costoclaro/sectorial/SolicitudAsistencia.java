package ar.com.costoclaro.sectorial;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Historia #31, criterio 6: pedido de asistencia técnica que una empresa le hace al INTI. */
@Entity
@Table(name = "solicitud_asistencia")
public class SolicitudAsistencia {

    public enum Estado { PENDIENTE, ATENDIDA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false)
    private String tema;

    @Column(nullable = false)
    private String mensaje;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado = Estado.PENDIENTE;

    @Column(name = "asesor_id")
    private Long asesorId;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "fecha_atencion")
    private LocalDateTime fechaAtencion;

    protected SolicitudAsistencia() {
    }

    public SolicitudAsistencia(Long empresaId, Long usuarioId, String tema, String mensaje) {
        this.empresaId = empresaId;
        this.usuarioId = usuarioId;
        this.tema = tema;
        this.mensaje = mensaje;
    }

    public void atender(Long asesorId) {
        this.estado = Estado.ATENDIDA;
        this.asesorId = asesorId;
        this.fechaAtencion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getEmpresaId() { return empresaId; }
    public Long getUsuarioId() { return usuarioId; }
    public String getTema() { return tema; }
    public String getMensaje() { return mensaje; }
    public Estado getEstado() { return estado; }
    public Long getAsesorId() { return asesorId; }
    public LocalDateTime getFecha() { return fecha; }
    public LocalDateTime getFechaAtencion() { return fechaAtencion; }
}
