package ar.com.costoclaro.alerta;

/** Historia #26: tipos de alerta. */
public enum TipoAlerta {
    MARGEN("Margen"),
    PRECIO_DESACTUALIZADO("Precio desactualizado"),
    ASESORAMIENTO("Asesoramiento");

    private final String descripcion;

    TipoAlerta(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
