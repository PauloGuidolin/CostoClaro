package ar.com.costoclaro.intervencion;

import java.util.List;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.empresa.EmpresaServicio;
import ar.com.costoclaro.intervencion.IntervencionDtos.Detalle;
import ar.com.costoclaro.intervencion.IntervencionDtos.GuardarIntervencion;
import ar.com.costoclaro.intervencion.IntervencionDtos.IntervencionFila;
import ar.com.costoclaro.producto.PrecioControlador;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/** Historia #32: el asesor registra intervenciones; la empresa las ve en modo lectura (criterio 6). */
@RestController
public class IntervencionControlador {

    private static final String ASESOR = "hasRole('ASESOR')";
    private static final String EMPRESA = "hasRole('ADMIN_EMPRESA')";

    private final IntervencionServicio servicio;
    private final EmpresaServicio empresas;

    public IntervencionControlador(IntervencionServicio servicio, EmpresaServicio empresas) {
        this.servicio = servicio;
        this.empresas = empresas;
    }

    private static Long usuario() {
        return SesionActual.usuario().id();
    }

    // ---------- Asesor ----------

    @GetMapping("/api/asesor/intervenciones")
    @PreAuthorize(ASESOR)
    public List<IntervencionFila> delAsesor() {
        return servicio.delAsesor(usuario());
    }

    @PostMapping("/api/asesor/empresas/{empresaId}/intervenciones")
    @PreAuthorize(ASESOR)
    @ResponseStatus(HttpStatus.CREATED)
    public Detalle crear(@PathVariable Long empresaId, @Valid @RequestBody GuardarIntervencion d) {
        return servicio.crear(usuario(), empresaId, d);
    }

    @GetMapping("/api/asesor/intervenciones/{id}")
    @PreAuthorize(ASESOR)
    public Detalle detalleAsesor(@PathVariable Long id) {
        return servicio.detalleAsesor(usuario(), id);
    }

    @PutMapping("/api/asesor/intervenciones/{id}")
    @PreAuthorize(ASESOR)
    public Detalle editar(@PathVariable Long id, @Valid @RequestBody GuardarIntervencion d) {
        return servicio.editar(usuario(), id, d);
    }

    @DeleteMapping("/api/asesor/intervenciones/{id}")
    @PreAuthorize(ASESOR)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(usuario(), id);
    }

    @GetMapping("/api/asesor/intervenciones/{id}/pdf")
    @PreAuthorize(ASESOR)
    public ResponseEntity<byte[]> pdfAsesor(@PathVariable Long id) {
        Detalle d = servicio.detalleAsesor(usuario(), id);
        return pdf(d);
    }

    // ---------- Empresa ----------

    @GetMapping("/api/intervenciones")
    @PreAuthorize(EMPRESA)
    public List<IntervencionFila> deEmpresa() {
        return servicio.deEmpresa(SesionActual.empresaId());
    }

    @GetMapping("/api/intervenciones/{id}")
    @PreAuthorize(EMPRESA)
    public Detalle detalleEmpresa(@PathVariable Long id) {
        return servicio.detalleEmpresa(SesionActual.empresaId(), id);
    }

    @GetMapping("/api/intervenciones/{id}/pdf")
    @PreAuthorize(EMPRESA)
    public ResponseEntity<byte[]> pdfEmpresa(@PathVariable Long id) {
        return pdf(servicio.detalleEmpresa(SesionActual.empresaId(), id));
    }

    private ResponseEntity<byte[]> pdf(Detalle d) {
        byte[] datos = servicio.pdf(d, empresas.membrete(d.intervencion().empresaId()));
        return PrecioControlador.archivo(datos, "informe-de-impacto-" + d.intervencion().id() + ".pdf", MediaType.APPLICATION_PDF_VALUE);
    }
}
