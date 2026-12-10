package ar.com.costoclaro.insumo;

/** Tipos de envase y embalaje (historia #12). */
public enum TipoEnvase {
    FRASCO("Frasco"),
    TAPA("Tapa"),
    ETIQUETA("Etiqueta"),
    LATA("Lata"),
    BOLSA("Bolsa"),
    CAJA("Caja"),
    OTRO("Otro");

    private final String descripcion;

    TipoEnvase(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() { return descripcion; }
}
