package ar.com.costoclaro.auditoria;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Registro de un cambio: quién, cuándo, qué y los valores anterior y nuevo. Nunca se modifica ni se borra. */
@Entity
@Table(name = "auditoria")
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "usuario_nombre", nullable = false)
    private String usuarioNombre;

    @Column(nullable = false)
    private String entidad;

    @Column(nullable = false)
    private String referencia;

    @Column(nullable = false)
    private String accion;

    @Column(name = "valor_anterior")
    private String valorAnterior;

    @Column(name = "valor_nuevo")
    private String valorNuevo;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    protected Auditoria() {
    }

    public Auditoria(Long empresaId, Long usuarioId, String usuarioNombre, String entidad, String referencia,
                     String accion, String valorAnterior, String valorNuevo) {
        this.empresaId = empresaId;
        this.usuarioId = usuarioId;
        this.usuarioNombre = usuarioNombre;
        this.entidad = entidad;
        this.referencia = referencia;
        this.accion = accion;
        this.valorAnterior = valorAnterior;
        this.valorNuevo = valorNuevo;
    }

    public Long getId() { return id; }
    public Long getEmpresaId() { return empresaId; }
    public Long getUsuarioId() { return usuarioId; }
    public String getUsuarioNombre() { return usuarioNombre; }
    public String getEntidad() { return entidad; }
    public String getReferencia() { return referencia; }
    public String getAccion() { return accion; }
    public String getValorAnterior() { return valorAnterior; }
    public String getValorNuevo() { return valorNuevo; }
    public LocalDateTime getFecha() { return fecha; }
}
