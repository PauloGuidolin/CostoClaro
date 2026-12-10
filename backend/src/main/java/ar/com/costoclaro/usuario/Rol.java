package ar.com.costoclaro.usuario;

/** Roles del sistema (ver punto 4 y 5 de la propuesta). */
public enum Rol {
    ADMIN_EMPRESA("Administrador de empresa", true),
    ENCARGADO_PRODUCCION("Encargado de producción", true),
    RESPONSABLE_COMERCIAL("Responsable comercial", true),
    ASESOR("Asesor técnico (INTI)", false),
    ADMIN_SISTEMA("Administrador del sistema", false);

    private final String descripcion;
    private final boolean deEmpresa;

    Rol(String descripcion, boolean deEmpresa) {
        this.descripcion = descripcion;
        this.deEmpresa = deEmpresa;
    }

    public String getDescripcion() { return descripcion; }

    /** Indica si el rol pertenece a una empresa (los asesores y el admin del sistema no). */
    public boolean esDeEmpresa() { return deEmpresa; }
}
