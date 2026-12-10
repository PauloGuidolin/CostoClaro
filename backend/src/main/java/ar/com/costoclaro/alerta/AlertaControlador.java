package ar.com.costoclaro.alerta;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.alerta.AlertaDtos.AlertaDto;
import ar.com.costoclaro.alerta.AlertaDtos.Contador;
import ar.com.costoclaro.seguridad.SesionActual;

/** Historia #26: todos los usuarios de la empresa ven y gestionan las alertas. */
@RestController
@RequestMapping("/api/alertas")
@PreAuthorize("hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')")
public class AlertaControlador {

    private final AlertaServicio servicio;

    public AlertaControlador(AlertaServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<AlertaDto> listar() {
        return servicio.listar(SesionActual.empresaId());
    }

    /** Criterio 4: cantidad que muestra la campana de la barra superior. */
    @GetMapping("/no-leidas")
    public Contador noLeidas() {
        return new Contador(servicio.noLeidas(SesionActual.empresaId()));
    }

    @PostMapping("/{id}/leer")
    public AlertaDto leer(@PathVariable Long id) {
        return servicio.leer(SesionActual.empresaId(), id);
    }

    @PostMapping("/leer-todas")
    public Contador leerTodas() {
        servicio.leerTodas(SesionActual.empresaId());
        return new Contador(0);
    }
}
