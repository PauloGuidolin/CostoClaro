package ar.com.costoclaro.categoria;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.categoria.CategoriaProductoDtos.CategoriaDto;
import ar.com.costoclaro.categoria.CategoriaProductoDtos.GuardarCategoria;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/** Historia #15. Administrador y encargado de producción gestionan; el responsable comercial consulta. */
@RestController
@RequestMapping("/api/categorias")
public class CategoriaProductoControlador {

    private static final String ESCRITURA = "hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION')";

    private final CategoriaProductoServicio servicio;

    public CategoriaProductoControlador(CategoriaProductoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')")
    public List<CategoriaDto> listar(@RequestParam(defaultValue = "false") boolean soloActivas) {
        return servicio.listar(SesionActual.empresaId(), soloActivas);
    }

    @PostMapping
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaDto crear(@Valid @RequestBody GuardarCategoria datos) {
        return servicio.crear(SesionActual.empresaId(), datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize(ESCRITURA)
    public CategoriaDto editar(@PathVariable Long id, @Valid @RequestBody GuardarCategoria datos) {
        return servicio.editar(SesionActual.empresaId(), id, datos);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(SesionActual.empresaId(), id);
    }
}
