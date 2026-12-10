package ar.com.costoclaro.comun;

import java.util.List;

/** Listas fijas usadas en formularios. Los rubros se administran desde la base de datos (tabla rubro, historia #33). */
public final class Catalogos {

    private Catalogos() {
    }

    public static final List<String> CONDICIONES_IVA = List.of(
            "RESPONSABLE_INSCRIPTO", "MONOTRIBUTO", "EXENTO");
}
