package ar.com.costoclaro.manoobra;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.manoobra.PuestoDtos.GuardarPuesto;
import ar.com.costoclaro.manoobra.PuestoDtos.PuestoDto;
import ar.com.costoclaro.seguridad.SesionActual;
import ar.com.costoclaro.usuario.Rol;
import jakarta.validation.Valid;

/** Historia #13. El administrador de empresa gestiona; el encargado de producción ve el costo hora, no los sueldos. */
@RestController
@RequestMapping("/api/puestos")
public class PuestoControlador {

    private final PuestoServicio servicio;

    public PuestoControlador(PuestoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION')")
    public List<PuestoDto> listar() {
        boolean verSueldos = SesionActual.usuario().rol() == Rol.ADMIN_EMPRESA;
        return servicio.listar(SesionActual.empresaId(), verSueldos);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    @ResponseStatus(HttpStatus.CREATED)
    public PuestoDto crear(@Valid @RequestBody GuardarPuesto datos) {
        return servicio.crear(SesionActual.empresaId(), datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public PuestoDto editar(@PathVariable Long id, @Valid @RequestBody GuardarPuesto datos) {
        return servicio.editar(SesionActual.empresaId(), id, datos);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void darDeBaja(@PathVariable Long id) {
        servicio.darDeBaja(SesionActual.empresaId(), id);
    }
}
