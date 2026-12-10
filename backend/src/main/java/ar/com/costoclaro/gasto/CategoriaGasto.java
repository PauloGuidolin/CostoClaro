package ar.com.costoclaro.gasto;

/** Categorías de gastos fijos (historia #14), usadas para el gráfico de distribución. */
public enum CategoriaGasto {
    EDIFICIO("Edificio"),
    PERSONAL_INDIRECTO("Personal indirecto"),
    SERVICIOS("Servicios"),
    MANTENIMIENTO("Mantenimiento"),
    SEGUROS("Seguros"),
    ADMINISTRACION("Administración"),
    IMPUESTOS("Impuestos y tasas"),
    OTROS("Otros");

    private final String descripcion;

    CategoriaGasto(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() { return descripcion; }
}
