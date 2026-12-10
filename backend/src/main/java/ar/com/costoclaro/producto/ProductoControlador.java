package ar.com.costoclaro.producto;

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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ar.com.costoclaro.empresa.EmpresaServicio;
import ar.com.costoclaro.producto.ProductoDtos.Costeo;
import ar.com.costoclaro.producto.ProductoDtos.DatosGenerales;
import ar.com.costoclaro.producto.ProductoDtos.Ficha;
import ar.com.costoclaro.producto.ProductoDtos.HojaCostos;
import ar.com.costoclaro.producto.ProductoDtos.Ingredientes;
import ar.com.costoclaro.producto.ProductoDtos.Presentaciones;
import ar.com.costoclaro.producto.ProductoDtos.Proceso;
import ar.com.costoclaro.producto.ProductoDtos.ProductoFila;
import ar.com.costoclaro.seguridad.SesionActual;
import jakarta.validation.Valid;

/**
 * Historias #16 a #20. Todos los usuarios de la empresa consultan; el administrador y el encargado de producción
 * cargan y modifican fichas técnicas.
 */
@RestController
@RequestMapping("/api/productos")
public class ProductoControlador {

    private static final String LECTURA = "hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION','RESPONSABLE_COMERCIAL')";
    private static final String ESCRITURA = "hasAnyRole('ADMIN_EMPRESA','ENCARGADO_PRODUCCION')";

    private final ProductoServicio servicio;
    private final EmpresaServicio empresas;

    public ProductoControlador(ProductoServicio servicio, EmpresaServicio empresas) {
        this.servicio = servicio;
        this.empresas = empresas;
    }

    @GetMapping
    @PreAuthorize(LECTURA)
    public List<ProductoFila> listar() {
        return servicio.listar(SesionActual.empresaId());
    }

    @GetMapping("/semielaborados")
    @PreAuthorize(LECTURA)
    public List<ProductoFila> semielaborados() {
        return servicio.semielaborados(SesionActual.empresaId());
    }

    @GetMapping("/{id}")
    @PreAuthorize(LECTURA)
    public Ficha ficha(@PathVariable Long id) {
        return servicio.ficha(SesionActual.empresaId(), id);
    }

    @GetMapping("/{id}/hoja")
    @PreAuthorize(LECTURA)
    public HojaCostos hoja(@PathVariable Long id) {
        return servicio.hoja(SesionActual.empresaId(), id);
    }

    /** Historia #21, criterio 6: hoja de costos en PDF de la presentación elegida. */
    @GetMapping("/{id}/hoja/pdf")
    @PreAuthorize(LECTURA)
    public ResponseEntity<byte[]> hojaPdf(@PathVariable Long id, @RequestParam(required = false) Long presentacionId) {
        Long empresaId = SesionActual.empresaId();
        HojaCostos hoja = servicio.hoja(empresaId, id);
        byte[] pdf = HojaCostosPdf.generar(hoja, presentacionId, empresas.membrete(empresaId));
        String nombre = "hoja-de-costos-" + hoja.nombre().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "") + ".pdf";
        return PrecioControlador.archivo(pdf, nombre, MediaType.APPLICATION_PDF_VALUE);
    }

    /** Vista previa del costo mientras se completa el asistente; no guarda nada. */
    @PostMapping("/costear")
    @PreAuthorize(ESCRITURA)
    public Costeo costear(@RequestBody Ficha ficha, @RequestParam(required = false) Long productoId) {
        return servicio.costear(SesionActual.empresaId(), ficha, productoId);
    }

    @PostMapping
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.CREATED)
    public Ficha crear(@Valid @RequestBody DatosGenerales datos) {
        return servicio.crear(SesionActual.empresaId(), datos);
    }

    @PutMapping("/{id}/datos")
    @PreAuthorize(ESCRITURA)
    public Ficha guardarDatos(@PathVariable Long id, @Valid @RequestBody DatosGenerales datos) {
        return servicio.guardarDatos(SesionActual.empresaId(), id, datos);
    }

    @PutMapping("/{id}/ingredientes")
    @PreAuthorize(ESCRITURA)
    public Ficha guardarIngredientes(@PathVariable Long id, @Valid @RequestBody Ingredientes datos) {
        return servicio.guardarIngredientes(SesionActual.empresaId(), id, datos);
    }

    @PutMapping("/{id}/proceso")
    @PreAuthorize(ESCRITURA)
    public Ficha guardarProceso(@PathVariable Long id, @Valid @RequestBody Proceso datos) {
        return servicio.guardarProceso(SesionActual.empresaId(), id, datos);
    }

    @PutMapping("/{id}/presentaciones")
    @PreAuthorize(ESCRITURA)
    public Ficha guardarPresentaciones(@PathVariable Long id, @Valid @RequestBody Presentaciones datos) {
        return servicio.guardarPresentaciones(SesionActual.empresaId(), id, datos);
    }

    @PostMapping("/{id}/duplicar")
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.CREATED)
    public Ficha duplicar(@PathVariable Long id) {
        return servicio.duplicar(SesionActual.empresaId(), id);
    }

    /** Historia #32, criterio 4: la empresa informa su volumen anual de producción (para estimar ahorros). */
    @PutMapping("/{id}/volumen")
    @PreAuthorize(ESCRITURA)
    public ProductoDtos.VolumenAnual guardarVolumen(@PathVariable Long id, @Valid @RequestBody ProductoDtos.VolumenAnual d) {
        return new ProductoDtos.VolumenAnual(servicio.guardarVolumen(SesionActual.empresaId(), id, d.volumenAnual()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(ESCRITURA)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void darDeBaja(@PathVariable Long id) {
        servicio.darDeBaja(SesionActual.empresaId(), id);
    }
}
