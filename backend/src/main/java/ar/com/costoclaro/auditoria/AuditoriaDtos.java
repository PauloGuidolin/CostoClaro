package ar.com.costoclaro.auditoria;

import java.time.LocalDateTime;
import java.util.List;

public final class AuditoriaDtos {

    private AuditoriaDtos() {
    }

    public record RegistroDto(Long id, LocalDateTime fecha, String usuario, String entidad, String referencia,
                              String accion, String valorAnterior, String valorNuevo) {

        public static RegistroDto de(Auditoria a) {
            return new RegistroDto(a.getId(), a.getFecha(), a.getUsuarioNombre(), a.getEntidad(), a.getReferencia(),
                    a.getAccion(), a.getValorAnterior(), a.getValorNuevo());
        }
    }

    public record PaginaAuditoria(List<RegistroDto> registros, int pagina, int totalPaginas, long total) {
    }
}
