package ar.com.costoclaro.producto;

/** Historia #16, criterio 3: los semielaborados se usan como ingrediente de otros productos y no tienen precio. */
public enum TipoProducto {
    TERMINADO("Producto terminado"),
    SEMIELABORADO("Semielaborado");

    private final String descripcion;

    TipoProducto(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() { return descripcion; }
}
