package ar.com.costoclaro.unidad;

import java.math.BigDecimal;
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

import ar.com.costoclaro.unidad.UnidadMedidaDtos.GuardarUnidad;
import ar.com.costoclaro.unidad.UnidadMedidaDtos.ResultadoConversion;
import ar.com.costoclaro.unidad.UnidadMedidaDtos.UnidadDto;
import jakarta.validation.Valid;

/** Historia #34. Cualquier usuario autenticado puede consultar; solo el administrador del sistema modifica. */
@RestController
@RequestMapping("/api/unidades")
public class UnidadMedidaControlador {

    private final UnidadMedidaServicio servicio;

    public UnidadMedidaControlador(UnidadMedidaServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<UnidadDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/convertir")
    public ResultadoConversion convertir(@RequestParam BigDecimal cantidad, @RequestParam Long de, @RequestParam Long a) {
        return servicio.convertir(cantidad, de, a);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN_SISTEMA')")
    @ResponseStatus(HttpStatus.CREATED)
    public UnidadDto crear(@Valid @RequestBody GuardarUnidad datos) {
        return servicio.crear(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_SISTEMA')")
    public UnidadDto editar(@PathVariable Long id, @Valid @RequestBody GuardarUnidad datos) {
        return servicio.editar(id, datos);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_SISTEMA')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
    }
}
