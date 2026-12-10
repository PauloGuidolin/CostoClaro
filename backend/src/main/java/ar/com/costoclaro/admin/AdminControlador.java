package ar.com.costoclaro.admin;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.admin.AdminDtos.AsesorDto;
import ar.com.costoclaro.admin.AdminDtos.EmpresaFila;
import ar.com.costoclaro.admin.AdminDtos.GuardarAsesor;
import ar.com.costoclaro.admin.AdminDtos.GuardarRubro;
import ar.com.costoclaro.admin.AdminDtos.Resumen;
import ar.com.costoclaro.admin.AdminDtos.RubroDto;
import jakarta.validation.Valid;

/** Historia #33: solo el administrador del sistema. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN_SISTEMA')")
public class AdminControlador {

    private final AdminServicio servicio;

    public AdminControlador(AdminServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/resumen")
    public Resumen resumen() {
        return servicio.resumen();
    }

    @GetMapping("/empresas")
    public List<EmpresaFila> empresas() {
        return servicio.empresas();
    }

    @PostMapping("/empresas/{id}/suspender")
    public EmpresaFila suspender(@PathVariable Long id) {
        return servicio.cambiarEstado(id, false);
    }

    @PostMapping("/empresas/{id}/reactivar")
    public EmpresaFila reactivar(@PathVariable Long id) {
        return servicio.cambiarEstado(id, true);
    }

    @GetMapping("/asesores")
    public List<AsesorDto> asesores() {
        return servicio.asesores();
    }

    @PostMapping("/asesores")
    public AsesorDto crearAsesor(@Valid @RequestBody GuardarAsesor d) {
        return servicio.crearAsesor(d);
    }

    @PutMapping("/asesores/{id}")
    public AsesorDto editarAsesor(@PathVariable Long id, @Valid @RequestBody GuardarAsesor d) {
        return servicio.editarAsesor(id, d);
    }

    @PostMapping("/asesores/{id}/baja")
    public AsesorDto bajaAsesor(@PathVariable Long id) {
        return servicio.cambiarEstadoAsesor(id, false);
    }

    @PostMapping("/asesores/{id}/reactivar")
    public AsesorDto reactivarAsesor(@PathVariable Long id) {
        return servicio.cambiarEstadoAsesor(id, true);
    }

    @GetMapping("/rubros")
    public List<RubroDto> rubros() {
        return servicio.rubros();
    }

    @PostMapping("/rubros")
    public RubroDto crearRubro(@Valid @RequestBody GuardarRubro d) {
        return servicio.crearRubro(d);
    }

    @PutMapping("/rubros/{id}")
    public RubroDto editarRubro(@PathVariable Long id, @Valid @RequestBody GuardarRubro d) {
        return servicio.editarRubro(id, d);
    }

    @PostMapping("/rubros/{id}/baja")
    public RubroDto bajaRubro(@PathVariable Long id) {
        return servicio.cambiarEstadoRubro(id, false);
    }

    @PostMapping("/rubros/{id}/reactivar")
    public RubroDto reactivarRubro(@PathVariable Long id) {
        return servicio.cambiarEstadoRubro(id, true);
    }
}
