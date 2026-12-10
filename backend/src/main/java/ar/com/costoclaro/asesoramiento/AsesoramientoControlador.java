package ar.com.costoclaro.asesoramiento;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.AccesoDto;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.AsesorOpcion;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.CompartirAcceso;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.ObservacionDto;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/** Historia #28: página "Asesoramiento" del administrador de la empresa. */
@RestController
@RequestMapping("/api/asesoramiento")
@PreAuthorize("hasRole('ADMIN_EMPRESA')")
public class AsesoramientoControlador {

    private final AsesoramientoServicio servicio;

    public AsesoramientoControlador(AsesoramientoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/asesores")
    public List<AsesorOpcion> asesores() {
        return servicio.asesoresDisponibles();
    }

    @GetMapping("/accesos")
    public List<AccesoDto> accesos() {
        return servicio.accesos(SesionActual.empresaId());
    }

    @PostMapping("/accesos")
    public AccesoDto compartir(@Valid @RequestBody CompartirAcceso d) {
        return servicio.compartir(SesionActual.empresaId(), SesionActual.usuario().id(), d);
    }

    @PostMapping("/accesos/{id}/revocar")
    public AccesoDto revocar(@PathVariable Long id) {
        return servicio.revocar(SesionActual.empresaId(), id);
    }

    @GetMapping("/observaciones")
    public List<ObservacionDto> observaciones() {
        return servicio.observacionesDeEmpresa(SesionActual.empresaId());
    }

    /** {@code ?atendida=false} la vuelve a abrir. */
    @PostMapping("/observaciones/{id}/atender")
    public ObservacionDto atender(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean atendida) {
        return servicio.atender(SesionActual.empresaId(), id, atendida);
    }
}
