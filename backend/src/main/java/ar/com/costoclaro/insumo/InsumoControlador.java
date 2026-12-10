package ar.com.costoclaro.insumo;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

import ar.com.costoclaro.comun.OpcionDto;
import ar.com.costoclaro.insumo.InsumoDtos.AjusteMasivo;
import ar.com.costoclaro.insumo.InsumoDtos.Exportar;
import ar.com.costoclaro.insumo.InsumoDtos.GuardarEnvase;
import ar.com.costoclaro.insumo.InsumoDtos.GuardarInsumo;
import ar.com.costoclaro.insumo.InsumoDtos.Historial;
import ar.com.costoclaro.insumo.InsumoDtos.InsumoDto;
import ar.com.costoclaro.insumo.InsumoDtos.VistaPreviaAjuste;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/**
 * Historias #8, #9, #10 y #12. Según la tabla de accesos: el administrador de empresa y el encargado de producción
 * pueden modificar; el responsable comercial solo consulta.
 */
@RestController
@RequestMapping("/api")
public class InsumoControlador {

    private static final String LECTURA = "hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')";
    private static final String ESCRITURA = "hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION')";
    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final InsumoServicio servicio;

    public InsumoControlador(InsumoServicio servicio) {
        this.servicio = servicio;
    }

    // ---------- Insumos ----------

    @GetMapping("/insumos")
    @PreAuthorize(LECTURA)
    public List<InsumoDto> listarInsumos() {
        return servicio.listar(SesionActual.empresaId(), TipoInsumo.INSUMO);
    }

    @GetMapping("/insumos/categorias")
    @PreAuthorize(LECTURA)
    public List<String> categorias() {
        return servicio.categorias(SesionActual.empresaId());
    }

    @PostMapping("/insumos")
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.CREATED)
    public InsumoDto crearInsumo(@Valid @RequestBody GuardarInsumo datos) {
        return servicio.crearInsumo(SesionActual.empresaId(), SesionActual.usuario().id(), datos);
    }

    @PutMapping("/insumos/{id}")
    @PreAuthorize(ESCRITURA)
    public InsumoDto editarInsumo(@PathVariable Long id, @Valid @RequestBody GuardarInsumo datos) {
        return servicio.editarInsumo(SesionActual.empresaId(), SesionActual.usuario().id(), id, datos);
    }

    @DeleteMapping("/insumos/{id}")
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void bajaInsumo(@PathVariable Long id) {
        servicio.darDeBaja(SesionActual.empresaId(), TipoInsumo.INSUMO, id);
    }

    @GetMapping("/insumos/{id}/historial")
    @PreAuthorize(LECTURA)
    public Historial historialInsumo(@PathVariable Long id, @RequestParam(defaultValue = "6") int meses) {
        return servicio.historial(SesionActual.empresaId(), TipoInsumo.INSUMO, id, meses);
    }

    @GetMapping("/insumos/{id}/historial/excel")
    @PreAuthorize(LECTURA)
    public ResponseEntity<byte[]> historialInsumoExcel(@PathVariable Long id, @RequestParam(defaultValue = "6") int meses) {
        return excel(servicio.exportarHistorial(SesionActual.empresaId(), TipoInsumo.INSUMO, id, meses), "historial-precios.xlsx");
    }

    @PostMapping("/insumos/excel")
    @PreAuthorize(LECTURA)
    public ResponseEntity<byte[]> exportarInsumos(@Valid @RequestBody Exportar datos) {
        return excel(servicio.exportar(SesionActual.empresaId(), TipoInsumo.INSUMO, datos.ids()), "insumos.xlsx");
    }

    @PostMapping("/insumos/actualizacion-masiva/vista-previa")
    @PreAuthorize(ESCRITURA)
    public VistaPreviaAjuste vistaPreviaAjuste(@Valid @RequestBody AjusteMasivo datos) {
        return servicio.vistaPrevia(SesionActual.empresaId(), TipoInsumo.INSUMO, datos);
    }

    @PostMapping("/insumos/actualizacion-masiva")
    @PreAuthorize(ESCRITURA)
    public Map<String, Integer> aplicarAjuste(@Valid @RequestBody AjusteMasivo datos) {
        return Map.of("actualizados", servicio.aplicarAjuste(SesionActual.empresaId(), SesionActual.usuario().id(), TipoInsumo.INSUMO, datos));
    }

    @PostMapping("/envases/actualizacion-masiva/vista-previa")
    @PreAuthorize(ESCRITURA)
    public VistaPreviaAjuste vistaPreviaAjusteEnvases(@Valid @RequestBody AjusteMasivo datos) {
        return servicio.vistaPrevia(SesionActual.empresaId(), TipoInsumo.ENVASE, datos);
    }

    @PostMapping("/envases/actualizacion-masiva")
    @PreAuthorize(ESCRITURA)
    public Map<String, Integer> aplicarAjusteEnvases(@Valid @RequestBody AjusteMasivo datos) {
        return Map.of("actualizados", servicio.aplicarAjuste(SesionActual.empresaId(), SesionActual.usuario().id(), TipoInsumo.ENVASE, datos));
    }

    // ---------- Envases ----------

    @GetMapping("/envases")
    @PreAuthorize(LECTURA)
    public List<InsumoDto> listarEnvases() {
        return servicio.listar(SesionActual.empresaId(), TipoInsumo.ENVASE);
    }

    @GetMapping("/envases/tipos")
    @PreAuthorize(LECTURA)
    public List<OpcionDto> tiposEnvase() {
        return servicio.tiposEnvase();
    }

    @PostMapping("/envases")
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.CREATED)
    public InsumoDto crearEnvase(@Valid @RequestBody GuardarEnvase datos) {
        return servicio.crearEnvase(SesionActual.empresaId(), SesionActual.usuario().id(), datos);
    }

    @PutMapping("/envases/{id}")
    @PreAuthorize(ESCRITURA)
    public InsumoDto editarEnvase(@PathVariable Long id, @Valid @RequestBody GuardarEnvase datos) {
        return servicio.editarEnvase(SesionActual.empresaId(), SesionActual.usuario().id(), id, datos);
    }

    @DeleteMapping("/envases/{id}")
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void bajaEnvase(@PathVariable Long id) {
        servicio.darDeBaja(SesionActual.empresaId(), TipoInsumo.ENVASE, id);
    }

    @GetMapping("/envases/{id}/historial")
    @PreAuthorize(LECTURA)
    public Historial historialEnvase(@PathVariable Long id, @RequestParam(defaultValue = "6") int meses) {
        return servicio.historial(SesionActual.empresaId(), TipoInsumo.ENVASE, id, meses);
    }

    @GetMapping("/envases/{id}/historial/excel")
    @PreAuthorize(LECTURA)
    public ResponseEntity<byte[]> historialEnvaseExcel(@PathVariable Long id, @RequestParam(defaultValue = "6") int meses) {
        return excel(servicio.exportarHistorial(SesionActual.empresaId(), TipoInsumo.ENVASE, id, meses), "historial-precios.xlsx");
    }

    @PostMapping("/envases/excel")
    @PreAuthorize(LECTURA)
    public ResponseEntity<byte[]> exportarEnvases(@Valid @RequestBody Exportar datos) {
        return excel(servicio.exportar(SesionActual.empresaId(), TipoInsumo.ENVASE, datos.ids()), "envases.xlsx");
    }

    private static ResponseEntity<byte[]> excel(byte[] contenido, String archivo) {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + archivo + "\"")
                .body(contenido);
    }
}
