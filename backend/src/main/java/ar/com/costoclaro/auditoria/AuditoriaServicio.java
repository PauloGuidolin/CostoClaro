package ar.com.costoclaro.auditoria;

import java.util.Map;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.auditoria.AuditoriaDtos.PaginaAuditoria;
import ar.com.costoclaro.auditoria.AuditoriaDtos.RegistroDto;
import ar.com.costoclaro.seguridad.UsuarioAutenticado;

/** Registro de auditoría de cambios de parámetros y recetas (requerimiento no funcional de auditoría). */
@Service
public class AuditoriaServicio {

    public static final String PARAMETROS = "PARAMETROS";
    public static final String RECETA = "RECETA";

    private static final int MAX_VALOR = 2000;
    private static final int TAMANO_PAGINA = 25;

    private final AuditoriaRepositorio registros;

    public AuditoriaServicio(AuditoriaRepositorio registros) {
        this.registros = registros;
    }

    /** Guarda un cambio a nombre del usuario autenticado (o "Sistema" si no hay sesión, por ejemplo en un proceso programado). */
    @Transactional
    public void registrar(Long empresaId, String entidad, String referencia, String accion, String anterior, String nuevo) {
        Long usuarioId = null;
        String nombre = "Sistema";
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado u) {
            usuarioId = u.id();
            nombre = u.nombre();
        }
        registros.save(new Auditoria(empresaId, usuarioId, nombre, entidad, recortar(referencia, 150), accion,
                recortar(anterior, MAX_VALOR), recortar(nuevo, MAX_VALOR)));
    }

    /**
     * Compara dos juegos de valores (campo → valor legible) y registra una fila por cada campo que cambió.
     * Los mapas deben tener las mismas claves, en el orden en que se quieren mostrar.
     */
    @Transactional
    public void registrarCambios(Long empresaId, String entidad, String accion, Map<String, String> antes, Map<String, String> despues) {
        antes.forEach((campo, valorAntes) -> {
            String valorDespues = despues.get(campo);
            if (!Objects.equals(valorAntes, valorDespues)) {
                registrar(empresaId, entidad, campo, accion, valorAntes, valorDespues);
            }
        });
    }

    @Transactional(readOnly = true)
    public PaginaAuditoria listar(Long empresaId, String entidad, int pagina) {
        var pedido = PageRequest.of(Math.max(pagina, 0), TAMANO_PAGINA);
        Page<Auditoria> p = entidad == null || entidad.isBlank()
                ? registros.findByEmpresaIdOrderByFechaDescIdDesc(empresaId, pedido)
                : registros.findByEmpresaIdAndEntidadOrderByFechaDescIdDesc(empresaId, entidad, pedido);
        return new PaginaAuditoria(p.map(RegistroDto::de).getContent(), p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }

    private static String recortar(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
