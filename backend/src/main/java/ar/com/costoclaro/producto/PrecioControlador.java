package ar.com.costoclaro.producto;

import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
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

import ar.com.costoclaro.comun.OpcionDto;
import ar.com.costoclaro.empresa.EmpresaServicio;
import ar.com.costoclaro.producto.PrecioDtos.DefinirPrecio;
import ar.com.costoclaro.producto.PrecioDtos.FilaLista;
import ar.com.costoclaro.producto.PrecioDtos.FormacionPrecio;
import ar.com.costoclaro.producto.PrecioDtos.PrecioHistorial;
import ar.com.costoclaro.producto.PrecioDtos.ResultadoPrecio;
import ar.com.costoclaro.producto.PrecioDtos.TipoLista;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/**
 * Historias #22 y #23. Todos los usuarios de la empresa consultan precios y simulan márgenes; el administrador y el
 * responsable comercial fijan el precio vigente.
 */
@RestController
@RequestMapping("/api/precios")
public class PrecioControlador {

    private static final String LECTURA = "hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')";
    private static final String FIJAR = "hasAnyRole('ADMIN_EMPRESA','RESPONSABLE_COMERCIAL')";

    private final PrecioServicio servicio;
    private final EmpresaServicio empresas;

    public PrecioControlador(PrecioServicio servicio, EmpresaServicio empresas) {
        this.servicio = servicio;
        this.empresas = empresas;
    }

    @GetMapping("/redondeos")
    @PreAuthorize(LECTURA)
    public List<OpcionDto> redondeos() {
        return servicio.redondeos();
    }

    @GetMapping("/productos/{id}")
    @PreAuthorize(LECTURA)
    public FormacionPrecio formacion(@PathVariable Long id) {
        return servicio.formacion(SesionActual.empresaId(), id);
    }

    @PostMapping("/productos/{id}/calcular")
    @PreAuthorize(LECTURA)
    public ResultadoPrecio calcular(@PathVariable Long id, @Valid @RequestBody DefinirPrecio datos) {
        return servicio.calcular(SesionActual.empresaId(), id, datos);
    }

    @PostMapping("/productos/{id}")
    @PreAuthorize(FIJAR)
    public FormacionPrecio guardar(@PathVariable Long id, @Valid @RequestBody DefinirPrecio datos) {
        return servicio.guardar(SesionActual.empresaId(), SesionActual.usuario().id(), id, datos);
    }

    @GetMapping("/productos/{id}/historial")
    @PreAuthorize(LECTURA)
    public List<PrecioHistorial> historial(@PathVariable Long id, @RequestParam Long presentacionId) {
        return servicio.historial(SesionActual.empresaId(), id, presentacionId);
    }

    @GetMapping("/lista")
    @PreAuthorize(LECTURA)
    public List<FilaLista> lista(@RequestParam(defaultValue = "MINORISTA") TipoLista tipo) {
        return servicio.lista(SesionActual.empresaId(), tipo, null, null);
    }

    @GetMapping("/lista/excel")
    @PreAuthorize(LECTURA)
    public ResponseEntity<byte[]> excel(@RequestParam(defaultValue = "MINORISTA") TipoLista tipo,
                                        @RequestParam(required = false) Long categoriaId, @RequestParam(required = false) String buscar) {
        Long empresaId = SesionActual.empresaId();
        byte[] datos = servicio.excel(empresaId, empresas.membrete(empresaId), tipo, categoriaId, buscar);
        return archivo(datos, nombre(tipo) + ".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    @GetMapping("/lista/pdf")
    @PreAuthorize(LECTURA)
    public ResponseEntity<byte[]> pdf(@RequestParam(defaultValue = "MINORISTA") TipoLista tipo,
                                      @RequestParam(required = false) Long categoriaId, @RequestParam(required = false) String buscar) {
        Long empresaId = SesionActual.empresaId();
        byte[] datos = servicio.pdf(empresaId, empresas.membrete(empresaId), tipo, categoriaId, buscar);
        return archivo(datos, nombre(tipo) + ".pdf", MediaType.APPLICATION_PDF_VALUE);
    }

    private static String nombre(TipoLista tipo) {
        return "lista-de-precios-" + tipo.name().toLowerCase();
    }

    public static ResponseEntity<byte[]> archivo(byte[] datos, String nombre, String tipo) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .contentType(MediaType.parseMediaType(tipo))
                .body(datos);
    }
}
