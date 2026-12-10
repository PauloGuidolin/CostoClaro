package ar.com.costoclaro.gasto;

import java.time.YearMonth;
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

import ar.com.costoclaro.gasto.GastoFijoDtos.GastoDto;
import ar.com.costoclaro.gasto.GastoFijoDtos.GuardarGasto;
import ar.com.costoclaro.gasto.GastoFijoDtos.ResumenMes;
import ar.com.costoclaro.comun.OpcionDto;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/** Historia #14. Según la tabla de accesos, solo el administrador de empresa. */
@RestController
@RequestMapping("/api/gastos")
@PreAuthorize("hasRole('ADMIN_EMPRESA')")
public class GastoFijoControlador {

    private final GastoFijoServicio servicio;

    public GastoFijoControlador(GastoFijoServicio servicio) {
        this.servicio = servicio;
    }

    /** Resumen del mes indicado (AAAA-MM); por defecto, el mes actual. */
    @GetMapping
    public ResumenMes resumen(@RequestParam(required = false) String periodo) {
        return servicio.resumen(SesionActual.empresaId(), periodo != null ? periodo : YearMonth.now().toString());
    }

    @GetMapping("/categorias")
    public List<OpcionDto> categorias() {
        return servicio.categorias();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GastoDto crear(@Valid @RequestBody GuardarGasto datos) {
        return servicio.crear(SesionActual.empresaId(), datos);
    }

    @PutMapping("/{id}")
    public GastoDto editar(@PathVariable Long id, @Valid @RequestBody GuardarGasto datos) {
        return servicio.editar(SesionActual.empresaId(), id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(SesionActual.empresaId(), id);
    }

    @PostMapping("/copiar-mes-anterior")
    public ResumenMes copiarMesAnterior(@RequestParam String periodo) {
        return servicio.copiarMesAnterior(SesionActual.empresaId(), periodo);
    }
}
