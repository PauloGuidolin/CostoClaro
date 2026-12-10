package ar.com.costoclaro.comun;

/** Valida CUIT/CUIL argentinos con el algoritmo de dígito verificador (módulo 11). */
public final class ValidadorCuit {

    private static final int[] PESOS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private ValidadorCuit() {
    }

    /** Quita guiones, puntos y espacios. */
    public static String normalizar(String cuit) {
        return cuit == null ? "" : cuit.replaceAll("[^0-9]", "");
    }

    public static boolean esValido(String cuit) {
        String c = normalizar(cuit);
        if (c.length() != 11) {
            return false;
        }
        int suma = 0;
        for (int i = 0; i < 10; i++) {
            suma += (c.charAt(i) - '0') * PESOS[i];
        }
        int resto = 11 - (suma % 11);
        int verificador = resto == 11 ? 0 : resto;
        if (verificador == 10) {
            return false;
        }
        return verificador == c.charAt(10) - '0';
    }
}
