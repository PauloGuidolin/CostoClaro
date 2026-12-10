package ar.com.costoclaro.simulador;

import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.empresa.EmpresaServicio;
import ar.com.costoclaro.seguridad.SesionActual;
import ar.com.costoclaro.simulador.SimuladorDtos.EscenarioDto;
import ar.com.costoclaro.simulador.SimuladorDtos.GuardarEscenario;
import ar.com.costoclaro.simulador.SimuladorDtos.Opciones;
import ar.com.costoclaro.simulador.SimuladorDtos.Resultado;
import ar.com.costoclaro.simulador.SimuladorDtos.Simular;
import jakarta.validation.Valid;

/** Historia #25: solo el administrador de empresa y el responsable comercial usan el simulador. */
@RestController
@RequestMapping("/api/simulador")
@PreAuthorize("hasAnyRole('ADMIN_EMPRESA','RESPONSABLE_COMERCIAL')")
public class SimuladorControlador {

    private final SimuladorServicio servicio;
    private final EmpresaServicio empresas;

    public SimuladorControlador(SimuladorServicio servicio, EmpresaServicio empresas) {
        this.servicio = servicio;
        this.empresas = empresas;
    }

    @GetMapping("/opciones")
    public Opciones opciones() {
        return servicio.opciones(SesionActual.empresaId());
    }

    @PostMapping("/simular")
    public Resultado simular(@Valid @RequestBody Simular d) {
        return servicio.simular(SesionActual.empresaId(), d.variables());
    }

    @PostMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@Valid @RequestBody Simular d) {
        Long empresaId = SesionActual.empresaId();
        byte[] datos = servicio.excel(empresaId, empresas.membrete(empresaId), d.variables());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("simulacion.xlsx").build().toString())
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(datos);
    }

    @GetMapping("/escenarios")
    public List<EscenarioDto> escenarios() {
        return servicio.escenarios(SesionActual.empresaId());
    }

    @PostMapping("/escenarios")
    public EscenarioDto guardar(@Valid @RequestBody GuardarEscenario d) {
        return servicio.guardar(SesionActual.empresaId(), SesionActual.usuario().id(), d);
    }

    @DeleteMapping("/escenarios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(SesionActual.empresaId(), id);
    }
}
