package ar.com.costoclaro.asesoramiento;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.AccesoEmpresa;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.MisEmpresas;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.NuevaObservacion;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.ObservacionDto;
import ar.com.costoclaro.categoria.CategoriaProductoDtos.CategoriaDto;
import ar.com.costoclaro.categoria.CategoriaProductoServicio;
import ar.com.costoclaro.empresa.EmpresaServicio;
import ar.com.costoclaro.insumo.InsumoServicio;
import ar.com.costoclaro.producto.HojaCostosPdf;
import ar.com.costoclaro.producto.PrecioControlador;
import ar.com.costoclaro.producto.ProductoDtos.HojaCostos;
import ar.com.costoclaro.producto.ProductoDtos.ProductoFila;
import ar.com.costoclaro.reporte.ReporteDtos.Filtros;
import ar.com.costoclaro.reporte.ReporteDtos.Reporte;
import ar.com.costoclaro.reporte.ReporteDtos.TipoReporte;
import ar.com.costoclaro.reporte.ReporteServicio;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/**
 * Historia #29: el asesor consulta en modo solo lectura las empresas que le compartieron sus costos. Las rutas de una
 * empresa replican las de la empresa ({@code /productos}, {@code /reportes}...) bajo {@code /api/asesor/empresas/{id}},
 * así el frontend reutiliza las mismas páginas. Ninguna ruta modifica datos de la empresa.
 */
@RestController
@RequestMapping("/api/asesor")
@PreAuthorize("hasRole('ASESOR')")
public class AsesorControlador {

    private final AsesoramientoServicio servicio;
    private final CategoriaProductoServicio categorias;
    private final InsumoServicio insumos;
    private final ReporteServicio reportes;
    private final EmpresaServicio empresas;

    public AsesorControlador(AsesoramientoServicio servicio, CategoriaProductoServicio categorias, InsumoServicio insumos,
                             ReporteServicio reportes, EmpresaServicio empresas) {
        this.servicio = servicio;
        this.categorias = categorias;
        this.insumos = insumos;
        this.reportes = reportes;
        this.empresas = empresas;
    }

    private static Long asesor() {
        return SesionActual.usuario().id();
    }

    @GetMapping("/empresas")
    public MisEmpresas misEmpresas() {
        return servicio.misEmpresas(asesor());
    }

    @GetMapping("/observaciones")
    public List<ObservacionDto> misObservaciones() {
        return servicio.observacionesDelAsesor(asesor(), null);
    }

    @GetMapping("/empresas/{empresaId}")
    public AccesoEmpresa empresa(@PathVariable Long empresaId) {
        return servicio.encabezado(asesor(), empresaId);
    }

    @GetMapping("/empresas/{empresaId}/productos")
    public List<ProductoFila> productos(@PathVariable Long empresaId) {
        return servicio.productos(asesor(), empresaId);
    }

    @GetMapping("/empresas/{empresaId}/productos/{id}/hoja")
    public HojaCostos hoja(@PathVariable Long empresaId, @PathVariable Long id) {
        return servicio.hoja(asesor(), empresaId, id);
    }

    @GetMapping("/empresas/{empresaId}/productos/{id}/hoja/pdf")
    public ResponseEntity<byte[]> hojaPdf(@PathVariable Long empresaId, @PathVariable Long id,
                                          @RequestParam(required = false) Long presentacionId) {
        HojaCostos h = servicio.hoja(asesor(), empresaId, id);
        return PrecioControlador.archivo(HojaCostosPdf.generar(h, presentacionId, empresas.membrete(empresaId)),
                "hoja-de-costos.pdf", MediaType.APPLICATION_PDF_VALUE);
    }

    @GetMapping("/empresas/{empresaId}/categorias")
    public List<CategoriaDto> categorias(@PathVariable Long empresaId) {
        Long alcance = servicio.acceso(asesor(), empresaId).getCategoriaId();
        return categorias.listar(empresaId, false).stream().filter(c -> alcance == null || alcance.equals(c.id())).toList();
    }

    @GetMapping("/empresas/{empresaId}/insumos/categorias")
    public List<String> categoriasInsumo(@PathVariable Long empresaId) {
        servicio.acceso(asesor(), empresaId);
        return insumos.categorias(empresaId);
    }

    @GetMapping("/empresas/{empresaId}/reportes/{tipo}")
    public Reporte reporte(@PathVariable Long empresaId, @PathVariable TipoReporte tipo, Filtros filtros) {
        return reportes.generar(empresaId, tipo, servicio.filtrosReporte(asesor(), empresaId, tipo, filtros));
    }

    @GetMapping("/empresas/{empresaId}/reportes/{tipo}/pdf")
    public ResponseEntity<byte[]> reportePdf(@PathVariable Long empresaId, @PathVariable TipoReporte tipo, Filtros filtros) {
        Reporte r = reporte(empresaId, tipo, filtros);
        return PrecioControlador.archivo(reportes.pdf(r, empresas.membrete(empresaId)), "reporte-" + tipo.name().toLowerCase() + ".pdf",
                MediaType.APPLICATION_PDF_VALUE);
    }

    @GetMapping("/empresas/{empresaId}/reportes/{tipo}/excel")
    public ResponseEntity<byte[]> reporteExcel(@PathVariable Long empresaId, @PathVariable TipoReporte tipo, Filtros filtros) {
        Reporte r = reporte(empresaId, tipo, filtros);
        return PrecioControlador.archivo(reportes.excel(r, empresas.membrete(empresaId)), "reporte-" + tipo.name().toLowerCase() + ".xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    @GetMapping("/empresas/{empresaId}/observaciones")
    public List<ObservacionDto> observaciones(@PathVariable Long empresaId) {
        servicio.acceso(asesor(), empresaId);
        return servicio.observacionesDelAsesor(asesor(), empresaId);
    }

    @PostMapping("/empresas/{empresaId}/observaciones")
    public ObservacionDto observar(@PathVariable Long empresaId, @Valid @RequestBody NuevaObservacion d) {
        return servicio.observar(asesor(), empresaId, d);
    }
}
