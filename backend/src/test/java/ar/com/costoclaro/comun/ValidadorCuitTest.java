package ar.com.costoclaro.comun;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ValidadorCuitTest {

    @Test
    void aceptaCuitValidoConOSinGuiones() {
        assertTrue(ValidadorCuit.esValido("30-71234567-1"));
        assertTrue(ValidadorCuit.esValido("30712345671"));
    }

    @Test
    void rechazaDigitoVerificadorIncorrecto() {
        assertFalse(ValidadorCuit.esValido("30-71234567-9"));
    }

    @Test
    void rechazaLongitudIncorrecta() {
        assertFalse(ValidadorCuit.esValido("30-7123456-1"));
        assertFalse(ValidadorCuit.esValido(null));
    }
}
