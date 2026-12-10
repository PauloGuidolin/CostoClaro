package ar.com.costoclaro.comun;

import java.util.Map;

import org.springframework.http.HttpStatus;

/** Error de negocio con el código HTTP que debe devolverse al cliente. */
public class ApiException extends RuntimeException {

    private final HttpStatus estado;
    private final Map<String, String> campos;

    public ApiException(HttpStatus estado, String mensaje) {
        this(estado, mensaje, null);
    }

    public ApiException(HttpStatus estado, String mensaje, Map<String, String> campos) {
        super(mensaje);
        this.estado = estado;
        this.campos = campos;
    }

    public HttpStatus getEstado() {
        return estado;
    }

    /** Errores por campo del formulario (puede ser null). */
    public Map<String, String> getCampos() {
        return campos;
    }

    /** Validación de negocio que marca campos concretos del formulario. */
    public static ApiException campos(Map<String, String> campos) {
        return new ApiException(HttpStatus.BAD_REQUEST, "Hay datos inválidos en el formulario", campos);
    }

    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, mensaje);
    }

    public static ApiException conflicto(String mensaje) {
        return new ApiException(HttpStatus.CONFLICT, mensaje);
    }

    public static ApiException invalido(String mensaje) {
        return new ApiException(HttpStatus.BAD_REQUEST, mensaje);
    }

    public static ApiException prohibido(String mensaje) {
        return new ApiException(HttpStatus.FORBIDDEN, mensaje);
    }

    public static ApiException noAutorizado(String mensaje) {
        return new ApiException(HttpStatus.UNAUTHORIZED, mensaje);
    }
}
