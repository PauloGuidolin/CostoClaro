package ar.com.costoclaro.alerta;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Historia #26. {@code clave} identifica la causa, así no se repite una alerta mientras siga abierta. */
@Entity
@Table(name = "alerta")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAlerta tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoAlerta estado = EstadoAlerta.NUEVA;

    @Column(nullable = false)
    private String clave;

    @Column(nullable = false)
    private String mensaje;

    @Column(name = "producto_id")
    private Long productoId;

    @Column(name = "insumo_id")
    private Long insumoId;

    private String ruta;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    protected Alerta() {
    }

    public Alerta(Long empresaId, TipoAlerta tipo, String clave, String mensaje, Long productoId, Long insumoId, String ruta) {
        this.empresaId = empresaId;
        this.tipo = tipo;
        this.clave = clave;
        this.mensaje = mensaje.length() > 500 ? mensaje.substring(0, 497) + "..." : mensaje;
        this.productoId = productoId;
        this.insumoId = insumoId;
        this.ruta = ruta;
    }

    public Long getId() { return id; }
    public Long getEmpresaId() { return empresaId; }
    public TipoAlerta getTipo() { return tipo; }
    public EstadoAlerta getEstado() { return estado; }
    public String getClave() { return clave; }
    public String getMensaje() { return mensaje; }
    public Long getProductoId() { return productoId; }
    public Long getInsumoId() { return insumoId; }
    public String getRuta() { return ruta; }
    public LocalDateTime getFecha() { return fecha; }
    public LocalDateTime getFechaResolucion() { return fechaResolucion; }

    public void marcarLeida() {
        if (estado == EstadoAlerta.NUEVA) estado = EstadoAlerta.LEIDA;
    }

    public void resolver() {
        if (estado != EstadoAlerta.RESUELTA) {
            estado = EstadoAlerta.RESUELTA;
            fechaResolucion = LocalDateTime.now();
        }
    }
}
