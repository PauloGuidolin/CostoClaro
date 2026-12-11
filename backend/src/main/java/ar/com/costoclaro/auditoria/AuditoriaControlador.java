package ar.com.costoclaro.auditoria;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.auditoria.AuditoriaDtos.PaginaAuditoria;
import ar.com.costoclaro.seguridad.SesionActual;

/** Registro de cambios de la empresa (parámetros de costeo y recetas). Solo lo ve el administrador de la empresa. */
@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaControlador {

    private final AuditoriaServicio servicio;

    public AuditoriaControlador(AuditoriaServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public PaginaAuditoria listar(@RequestParam(required = false) String entidad,
                                  @RequestParam(defaultValue = "0") int pagina) {
        return servicio.listar(SesionActual.empresaId(), entidad, pagina);
    }
}
