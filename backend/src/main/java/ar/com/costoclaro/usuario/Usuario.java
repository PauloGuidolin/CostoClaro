package ar.com.costoclaro.usuario;

import java.time.LocalDateTime;

import ar.com.costoclaro.empresa.Empresa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

    public static final int MAX_INTENTOS = 5;
    public static final int MINUTOS_BLOQUEO = 15;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nulo para asesores y administradores del sistema. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    private String telefono;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Rol rol;

    private String organismo;

    @Column(nullable = false)
    private String especialidad;

    private boolean activo = true;

    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos = 0;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta = LocalDateTime.now();

    /** Historia #26, criterio 7: recibe el resumen diario de alertas por email. */
    @Column(name = "resumen_alertas", nullable = false)
    private boolean resumenAlertas = false;

    /** Historia #5, criterio 5: solo valen los tokens emitidos con esta versión. */
    @Column(name = "version_sesion", nullable = false)
    private int versionSesion = 0;

    public boolean estaBloqueado() {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(LocalDateTime.now());
    }

    /** Registra un intento fallido y bloquea la cuenta al llegar al máximo. */
    public void registrarIntentoFallido() {
        intentosFallidos++;
        if (intentosFallidos >= MAX_INTENTOS) {
            bloqueadoHasta = LocalDateTime.now().plusMinutes(MINUTOS_BLOQUEO);
            intentosFallidos = 0;
        }
    }

    public void registrarIngresoExitoso() {
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    public Long getId() { return id; }
    public Empresa getEmpresa() { return empresa; }
    public void setEmpresa(Empresa empresa) { this.empresa = empresa; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public String getOrganismo() { return organismo; }
    public void setOrganismo(String organismo) { this.organismo = organismo; }
    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public int getIntentosFallidos() { return intentosFallidos; }
    public LocalDateTime getBloqueadoHasta() { return bloqueadoHasta; }
    public LocalDateTime getFechaAlta() { return fechaAlta; }
    public boolean isResumenAlertas() { return resumenAlertas; }
    public int getVersionSesion() { return versionSesion; }

    /** Cierra todas las sesiones abiertas: los tokens emitidos hasta ahora dejan de valer. */
    public void cerrarSesiones() {
        versionSesion++;
    }
    public void setResumenAlertas(boolean resumenAlertas) { this.resumenAlertas = resumenAlertas; }
}
