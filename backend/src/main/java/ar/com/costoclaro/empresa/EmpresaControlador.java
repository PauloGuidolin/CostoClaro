package ar.com.costoclaro.empresa;

import java.io.IOException;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.empresa.EmpresaDtos.EditarEmpresa;
import ar.com.costoclaro.empresa.EmpresaDtos.EmpresaDto;
import ar.com.costoclaro.empresa.EmpresaDtos.ParametrosDto;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/** Historia #6: datos de la empresa y parámetros de costeo. */
@RestController
@RequestMapping("/api/empresa")
public class EmpresaControlador {

    private final EmpresaServicio servicio;

    public EmpresaControlador(EmpresaServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')")
    public EmpresaDto obtener() {
        return servicio.obtener(SesionActual.empresaId());
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public EmpresaDto editar(@Valid @RequestBody EditarEmpresa datos) {
        return servicio.editar(SesionActual.empresaId(), datos);
    }

    /** Logo para los documentos exportados. Devuelve 204 si la empresa no tiene logo. */
    @GetMapping("/logo")
    @PreAuthorize("hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')")
    public ResponseEntity<byte[]> logo() {
        EmpresaDtos.Logo logo = servicio.logo(SesionActual.empresaId());
        if (logo == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noCache())
                .contentType(MediaType.parseMediaType(logo.tipo())).body(logo.datos());
    }

    @PutMapping(value = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public EmpresaDto guardarLogo(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return servicio.guardarLogo(SesionActual.empresaId(), archivo.getBytes(), archivo.getContentType());
    }

    @DeleteMapping("/logo")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public EmpresaDto quitarLogo() {
        return servicio.quitarLogo(SesionActual.empresaId());
    }

    @GetMapping("/parametros")
    @PreAuthorize("hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')")
    public ParametrosDto parametros() {
        return servicio.obtenerParametros(SesionActual.empresaId());
    }

    @PutMapping("/parametros")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public ParametrosDto editarParametros(@Valid @RequestBody ParametrosDto datos) {
        return servicio.editarParametros(SesionActual.empresaId(), datos);
    }
}
