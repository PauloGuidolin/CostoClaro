package ar.com.costoclaro.sectorial;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.producto.PrecioControlador;
import ar.com.costoclaro.sectorial.SectorialDtos.Comparativa;
import ar.com.costoclaro.sectorial.SectorialDtos.Filtros;
import ar.com.costoclaro.sectorial.SectorialDtos.GuardarProductoTipo;
import ar.com.costoclaro.sectorial.SectorialDtos.Indicadores;
import ar.com.costoclaro.sectorial.SectorialDtos.NuevaSolicitud;
import ar.com.costoclaro.sectorial.SectorialDtos.ProductoTipoDto;
import ar.com.costoclaro.sectorial.SectorialDtos.SolicitudDto;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/** Historias #30 (asesor), #31 (empresa) y el catálogo de tipos de producto del sector (administrador del sistema). */
@RestController
public class SectorialControlador {

    private static final String ASESOR = "hasRole('ASESOR')";
    private static final String COMPARATIVA = "hasAnyRole('ADMIN_EMPRESA','RESPONSABLE_COMERCIAL')";
    private static final String EMPRESA = "hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')";
    private static final String ADMIN = "hasRole('ADMIN_SISTEMA')";

    private final SectorialServicio servicio;

    public SectorialControlador(SectorialServicio servicio) {
        this.servicio = servicio;
    }

    // ---------- Tipos de producto ----------

    @GetMapping("/api/productos-tipo")
    @PreAuthorize(EMPRESA)
    public List<ProductoTipoDto> tiposActivos() {
        return servicio.tiposActivos();
    }

    @GetMapping("/api/admin/productos-tipo")
    @PreAuthorize(ADMIN)
    public List<ProductoTipoDto> tiposAdmin() {
        return servicio.tiposAdmin();
    }

    @PostMapping("/api/admin/productos-tipo")
    @PreAuthorize(ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoTipoDto crearTipo(@Valid @RequestBody GuardarProductoTipo d) {
        return servicio.crearTipo(d);
    }

    @PutMapping("/api/admin/productos-tipo/{id}")
    @PreAuthorize(ADMIN)
    public ProductoTipoDto editarTipo(@PathVariable Long id, @Valid @RequestBody GuardarProductoTipo d) {
        return servicio.editarTipo(id, d);
    }

    @PostMapping("/api/admin/productos-tipo/{id}/baja")
    @PreAuthorize(ADMIN)
    public ProductoTipoDto bajaTipo(@PathVariable Long id) {
        return servicio.cambiarEstadoTipo(id, false);
    }

    @PostMapping("/api/admin/productos-tipo/{id}/reactivar")
    @PreAuthorize(ADMIN)
    public ProductoTipoDto reactivarTipo(@PathVariable Long id) {
        return servicio.cambiarEstadoTipo(id, true);
    }

    // ---------- Indicadores sectoriales (asesor) ----------

    @GetMapping("/api/asesor/indicadores/filtros")
    @PreAuthorize(ASESOR)
    public Filtros filtros() {
        return servicio.filtros();
    }

    @GetMapping("/api/asesor/indicadores")
    @PreAuthorize(ASESOR)
    public Indicadores indicadores(@RequestParam String rubro, @RequestParam(required = false) String periodo) {
        return servicio.indicadores(rubro, periodo);
    }

    @GetMapping("/api/asesor/indicadores/pdf")
    @PreAuthorize(ASESOR)
    public ResponseEntity<byte[]> pdf(@RequestParam String rubro, @RequestParam(required = false) String periodo) {
        Indicadores i = servicio.indicadores(rubro, periodo);
        return PrecioControlador.archivo(servicio.pdf(i), "indicadores-sectoriales-" + i.periodo() + ".pdf", MediaType.APPLICATION_PDF_VALUE);
    }

    @GetMapping("/api/asesor/indicadores/excel")
    @PreAuthorize(ASESOR)
    public ResponseEntity<byte[]> excel(@RequestParam String rubro, @RequestParam(required = false) String periodo) {
        Indicadores i = servicio.indicadores(rubro, periodo);
        return PrecioControlador.archivo(servicio.excel(i), "indicadores-sectoriales-" + i.periodo() + ".xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    // ---------- Solicitudes de asistencia (asesor) ----------

    @GetMapping("/api/asesor/solicitudes")
    @PreAuthorize(ASESOR)
    public List<SolicitudDto> solicitudes() {
        return servicio.solicitudesParaAsesores();
    }

    @GetMapping("/api/asesor/solicitudes/pendientes")
    @PreAuthorize(ASESOR)
    public Map<String, Long> pendientes() {
        return Map.of("pendientes", servicio.solicitudesPendientes());
    }

    @PostMapping("/api/asesor/solicitudes/{id}/atender")
    @PreAuthorize(ASESOR)
    public SolicitudDto atender(@PathVariable Long id) {
        return servicio.atender(SesionActual.usuario().id(), id);
    }

    // ---------- Comparativa (empresa) ----------

    @GetMapping("/api/comparativa")
    @PreAuthorize(COMPARATIVA)
    public Comparativa comparativa() {
        return servicio.comparativa(SesionActual.empresaId());
    }

    @GetMapping("/api/comparativa/solicitudes")
    @PreAuthorize(COMPARATIVA)
    public List<SolicitudDto> misSolicitudes() {
        return servicio.solicitudesDeEmpresa(SesionActual.empresaId());
    }

    @PostMapping("/api/comparativa/solicitudes")
    @PreAuthorize(COMPARATIVA)
    @ResponseStatus(HttpStatus.CREATED)
    public SolicitudDto solicitar(@Valid @RequestBody NuevaSolicitud d) {
        return servicio.solicitar(SesionActual.empresaId(), SesionActual.usuario().id(), d);
    }
}
