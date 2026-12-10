package ar.com.costoclaro.empresa;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Basic;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Lob;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "empresa")
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "razon_social", nullable = false)
    private String razonSocial;

    @Column(nullable = false, unique = true)
    private String cuit;

    @Column(nullable = false)
    private String rubro;

    @Column(name = "condicion_iva", nullable = false)
    private String condicionIva = "RESPONSABLE_INSCRIPTO";

    private String domicilio;

    @Column(nullable = false)
    private String localidad;

    @Column(name = "participa_indicadores", nullable = false)
    private boolean participaIndicadores = false;

    @Column(nullable = false)
    private boolean activa = true;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta = LocalDateTime.now();

    /** Logo para los PDF y Excel exportados (historias #21, #23 y #27). Se carga perezosamente. */
    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(columnDefinition = "MEDIUMBLOB")
    private byte[] logo;

    @Column(name = "logo_tipo")
    private String logoTipo;

    public Long getId() { return id; }
    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public String getCuit() { return cuit; }
    public void setCuit(String cuit) { this.cuit = cuit; }
    public String getRubro() { return rubro; }
    public void setRubro(String rubro) { this.rubro = rubro; }
    public String getCondicionIva() { return condicionIva; }
    public void setCondicionIva(String condicionIva) { this.condicionIva = condicionIva; }
    public String getDomicilio() { return domicilio; }
    public void setDomicilio(String domicilio) { this.domicilio = domicilio; }
    public String getLocalidad() { return localidad; }
    public void setLocalidad(String localidad) { this.localidad = localidad; }
    public boolean isParticipaIndicadores() { return participaIndicadores; }
    public void setParticipaIndicadores(boolean participaIndicadores) { this.participaIndicadores = participaIndicadores; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public LocalDateTime getFechaAlta() { return fechaAlta; }

    public byte[] getLogo() { return logo; }
    public String getLogoTipo() { return logoTipo; }
    public void setLogo(byte[] logo, String tipo) {
        this.logo = logo;
        this.logoTipo = tipo;
    }
}
