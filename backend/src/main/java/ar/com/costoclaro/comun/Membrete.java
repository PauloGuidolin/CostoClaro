package ar.com.costoclaro.comun;

import java.time.LocalDate;

/**
 * Datos de la empresa que encabezan los documentos exportados (PDF y Excel): logo, razón social, CUIT, condición
 * frente al IVA, domicilio y fecha de emisión (historias #21, #23 y #27). {@code logo} puede ser null.
 */
public record Membrete(String razonSocial, String cuit, String condicionIva, String domicilio, byte[] logo, LocalDate fecha) {

    /** "30-71234567-1" a partir de "30712345671". */
    public String cuitFormateado() {
        if (cuit == null || cuit.length() != 11) return cuit;
        return cuit.substring(0, 2) + "-" + cuit.substring(2, 10) + "-" + cuit.substring(10);
    }

    public String condicionIvaTexto() {
        if (condicionIva == null) return "";
        return switch (condicionIva) {
            case "RESPONSABLE_INSCRIPTO" -> "IVA Responsable Inscripto";
            case "MONOTRIBUTO" -> "Monotributo";
            case "EXENTO" -> "IVA Exento";
            default -> condicionIva;
        };
    }
}
