package ar.com.costoclaro.panel;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.panel.PanelDtos.Panel;
import ar.com.costoclaro.seguridad.SesionActual;

/** Historia #24. */
@RestController
@RequestMapping("/api/panel")
public class PanelControlador {

    private final PanelServicio servicio;

    public PanelControlador(PanelServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')")
    public Panel panel() {
        return servicio.panel(SesionActual.empresaId());
    }
}
