package ar.com.costoclaro.usuario;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.seguridad.SesionActual;
import ar.com.costoclaro.usuario.UsuarioDtos.CambiarEstado;
import ar.com.costoclaro.usuario.UsuarioDtos.CambiarPassword;
import ar.com.costoclaro.usuario.UsuarioDtos.CrearUsuario;
import ar.com.costoclaro.usuario.UsuarioDtos.EditarPerfil;
import ar.com.costoclaro.usuario.UsuarioDtos.EditarUsuario;
import ar.com.costoclaro.usuario.UsuarioDtos.UsuarioDto;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class UsuarioControlador {

    private final UsuarioServicio servicio;
    private final ar.com.costoclaro.seguridad.JwtService jwt;

    public UsuarioControlador(UsuarioServicio servicio, ar.com.costoclaro.seguridad.JwtService jwt) {
        this.servicio = servicio;
        this.jwt = jwt;
    }

    // ---------- Usuarios de la empresa (solo administrador de empresa) ----------

    @GetMapping("/usuarios")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public List<UsuarioDto> listar() {
        return servicio.listar(SesionActual.empresaId());
    }

    @PostMapping("/usuarios")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto crear(@Valid @RequestBody CrearUsuario datos) {
        return servicio.crear(SesionActual.empresaId(), datos);
    }

    @PutMapping("/usuarios/{id}")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public UsuarioDto editar(@PathVariable Long id, @Valid @RequestBody EditarUsuario datos) {
        return servicio.editar(SesionActual.empresaId(), id, datos);
    }

    @PatchMapping("/usuarios/{id}/estado")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public UsuarioDto cambiarEstado(@PathVariable Long id, @RequestBody CambiarEstado datos) {
        return servicio.cambiarEstado(SesionActual.empresaId(), id, datos.activo());
    }

    // ---------- Mi perfil (cualquier usuario autenticado) ----------

    @GetMapping("/perfil")
    public UsuarioDto perfil() {
        return servicio.perfil(SesionActual.usuario().id());
    }

    @PutMapping("/perfil")
    public UsuarioDto editarPerfil(@Valid @RequestBody EditarPerfil datos) {
        return servicio.editarPerfil(SesionActual.usuario().id(), datos);
    }

    /** Historia #26, criterio 7: resumen diario de alertas por email (solo administrador de empresa). */
    @PutMapping("/perfil/resumen-alertas")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public UsuarioDto resumenAlertas(@RequestBody UsuarioDtos.ResumenAlertas datos) {
        return servicio.cambiarResumenAlertas(SesionActual.usuario().id(), datos.activo());
    }

    /** Historia #5, criterio 5: cierra las demás sesiones y devuelve el token nuevo de esta sesión. */
    @PutMapping("/perfil/password")
    public java.util.Map<String, String> cambiarPassword(@Valid @RequestBody CambiarPassword datos,
                                                         @org.springframework.web.bind.annotation.RequestHeader("Authorization") String autorizacion) {
        var actual = jwt.leer(autorizacion.substring(7));
        boolean recordarme = actual != null && java.time.Duration.between(actual.emitido(), actual.vence()).toHours() > 24;
        return java.util.Map.of("token", servicio.cambiarPassword(SesionActual.usuario().id(), datos, recordarme));
    }
}
