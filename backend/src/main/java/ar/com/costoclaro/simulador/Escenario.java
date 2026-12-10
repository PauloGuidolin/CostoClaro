package ar.com.costoclaro.simulador;

import java.time.LocalDateTime;

import ar.com.costoclaro.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Escenario guardado del simulador (historia #25, criterio 6). Las variables se guardan como JSON. */
@Entity
@Table(name = "escenario")
public class Escenario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String variables;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    protected Escenario() {
    }

    public Escenario(Long empresaId, String nombre, String variables, Usuario usuario) {
        this.empresaId = empresaId;
        this.nombre = nombre;
        this.variables = variables;
        this.usuario = usuario;
    }

    public Long getId() { return id; }
    public Long getEmpresaId() { return empresaId; }
    public String getNombre() { return nombre; }
    public String getVariables() { return variables; }
    public Usuario getUsuario() { return usuario; }
    public LocalDateTime getFecha() { return fecha; }

    /** Guardar con un nombre que ya existe actualiza ese escenario. */
    public void actualizar(String variables, Usuario usuario) {
        this.variables = variables;
        this.usuario = usuario;
        this.fecha = LocalDateTime.now();
    }
}
