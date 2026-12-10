package ar.com.costoclaro.unidad;

/** Magnitudes físicas de las unidades de medida, cada una con su unidad base (historia #34). */
public enum Magnitud {
    MASA("Masa", "kg"),
    VOLUMEN("Volumen", "l"),
    CANTIDAD("Cantidad", "u");

    private final String descripcion;
    private final String simboloBase;

    Magnitud(String descripcion, String simboloBase) {
        this.descripcion = descripcion;
        this.simboloBase = simboloBase;
    }

    public String getDescripcion() { return descripcion; }

    public String getSimboloBase() { return simboloBase; }
}
