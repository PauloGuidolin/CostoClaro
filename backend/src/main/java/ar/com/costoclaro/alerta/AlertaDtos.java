package ar.com.costoclaro.alerta;

import java.time.LocalDateTime;

/** Historia #26. */
public final class AlertaDtos {

    private AlertaDtos() {
    }

    public record AlertaDto(Long id, TipoAlerta tipo, String tipoDescripcion, EstadoAlerta estado, String mensaje, String ruta,
                            LocalDateTime fecha) {
        static AlertaDto de(Alerta a) {
            return new AlertaDto(a.getId(), a.getTipo(), a.getTipo().getDescripcion(), a.getEstado(), a.getMensaje(), a.getRuta(),
                    a.getFecha());
        }
    }

    public record Contador(long noLeidas) {
    }
}
