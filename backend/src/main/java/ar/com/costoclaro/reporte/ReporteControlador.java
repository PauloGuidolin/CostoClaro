package ar.com.costoclaro.reporte;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.empresa.EmpresaServicio;
import ar.com.costoclaro.reporte.ReporteDtos.Filtros;
import ar.com.costoclaro.reporte.ReporteDtos.Reporte;
import ar.com.costoclaro.reporte.ReporteDtos.TipoReporte;
import ar.com.costoclaro.seguridad.SesionActual;

/**
 * Historia #27: el administrador de empresa y el responsable comercial generan reportes. Los filtros llegan como
 * parámetros (?desde=2026-07&hasta=2026-12&categoriaId=...&productoId=...&categoriaInsumo=...&mezcla=2:50,3:50).
 */
@RestController
@RequestMapping("/api/reportes")
@PreAuthorize("hasAnyRole('ADMIN_EMPRESA','RESPONSABLE_COMERCIAL')")
public class ReporteControlador {

    private final ReporteServicio servicio;
    private final EmpresaServicio empresas;

    public ReporteControlador(ReporteServicio servicio, EmpresaServicio empresas) {
        this.servicio = servicio;
        this.empresas = empresas;
    }

    /** Vista previa (criterio 3). */
    @GetMapping("/{tipo}")
    public Reporte ver(@PathVariable TipoReporte tipo, Filtros filtros) {
        return servicio.generar(SesionActual.empresaId(), tipo, filtros);
    }

    @GetMapping("/{tipo}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable TipoReporte tipo, Filtros filtros) {
        Long empresaId = SesionActual.empresaId();
        Reporte r = servicio.generar(empresaId, tipo, filtros);
        return archivo(servicio.pdf(r, empresas.membrete(empresaId)), nombre(tipo) + ".pdf", MediaType.APPLICATION_PDF_VALUE);
    }

    @GetMapping("/{tipo}/excel")
    public ResponseEntity<byte[]> excel(@PathVariable TipoReporte tipo, Filtros filtros) {
        Long empresaId = SesionActual.empresaId();
        Reporte r = servicio.generar(empresaId, tipo, filtros);
        return archivo(servicio.excel(r, empresas.membrete(empresaId)), nombre(tipo) + ".xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    private static String nombre(TipoReporte tipo) {
        return "reporte-" + tipo.name().toLowerCase();
    }

    private static ResponseEntity<byte[]> archivo(byte[] datos, String nombre, String tipo) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .contentType(MediaType.parseMediaType(tipo))
                .body(datos);
    }
}
