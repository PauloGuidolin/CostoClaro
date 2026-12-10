package ar.com.costoclaro.sectorial;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tipo de producto común a todo el sector (ej. "Duraznos en almíbar"). Las categorías son de cada empresa; este catálogo
 * permite agrupar productos de distintas empresas en los indicadores sectoriales (historias #30 y #31).
 */
@Entity
@Table(name = "producto_tipo")
public class ProductoTipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    /** Rubro sugerido, solo para ordenar la lista; {@code null} = cualquiera. */
    private String rubro;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(nullable = false)
    private int orden;

    protected ProductoTipo() {
    }

    public ProductoTipo(String nombre, String rubro, int orden) {
        this.nombre = nombre;
        this.rubro = rubro;
        this.orden = orden;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getRubro() { return rubro; }
    public void setRubro(String rubro) { this.rubro = rubro; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public int getOrden() { return orden; }
}
