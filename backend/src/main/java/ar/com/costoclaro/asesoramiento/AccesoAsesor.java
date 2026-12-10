package ar.com.costoclaro.asesoramiento;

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

/** Historia #28: acceso de solo lectura que una empresa le da a un asesor técnico del INTI. */
@Entity
@Table(name = "acceso_asesor")
public class AccesoAsesor {

    public enum Estado { ACTIVO, REVOCADO, VENCIDO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false)
    private Long empresaId;

    @Column(name = "asesor_id", nullable = false)
    private Long asesorId;

    /** {@code null} = todos los productos. */
    @Column(name = "categoria_id")
    private Long categoriaId;

    /** Último día con acceso. */
    @Column(nullable = false)
    private LocalDate vigencia;

    @Column(name = "incluye_gastos", nullable = false)
    private boolean incluyeGastos = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado = Estado.ACTIVO;

    @Column(name = "otorgado_por")
    private Long otorgadoPor;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta = LocalDateTime.now();

    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    protected AccesoAsesor() {
    }

    public AccesoAsesor(Long empresaId, Long asesorId, Long categoriaId, LocalDate vigencia, boolean incluyeGastos, Long otorgadoPor) {
        this.empresaId = empresaId;
        this.asesorId = asesorId;
        this.categoriaId = categoriaId;
        this.vigencia = vigencia;
        this.incluyeGastos = incluyeGastos;
        this.otorgadoPor = otorgadoPor;
    }

    /** Vigente = activo y con la fecha de vigencia sin pasar (el último día todavía tiene acceso). */
    public boolean vigente() {
        return estado == Estado.ACTIVO && !vigencia.isBefore(LocalDate.now());
    }

    public void revocar() {
        estado = Estado.REVOCADO;
        fechaBaja = LocalDateTime.now();
    }

    public void vencer() {
        estado = Estado.VENCIDO;
        fechaBaja = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getEmpresaId() { return empresaId; }
    public Long getAsesorId() { return asesorId; }
    public Long getCategoriaId() { return categoriaId; }
    public LocalDate getVigencia() { return vigencia; }
    public boolean isIncluyeGastos() { return incluyeGastos; }
    public Estado getEstado() { return estado; }
    public LocalDateTime getFechaAlta() { return fechaAlta; }
    public LocalDateTime getFechaBaja() { return fechaBaja; }
}
