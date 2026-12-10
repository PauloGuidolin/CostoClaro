package ar.com.costoclaro.producto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.alerta.AlertaServicio;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.comun.DocumentoPdf;
import ar.com.costoclaro.comun.ExportadorExcel;
import ar.com.costoclaro.comun.Membrete;
import ar.com.costoclaro.comun.OpcionDto;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.costeo.CalculadoraCostos.Redondeo;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.producto.PrecioDtos.DefinirPrecio;
import ar.com.costoclaro.producto.PrecioDtos.FilaLista;
import ar.com.costoclaro.producto.PrecioDtos.FormacionPrecio;
import ar.com.costoclaro.producto.PrecioDtos.PrecioHistorial;
import ar.com.costoclaro.producto.PrecioDtos.PrecioVigente;
import ar.com.costoclaro.producto.PrecioDtos.PresentacionPrecio;
import ar.com.costoclaro.producto.PrecioDtos.ResultadoPrecio;
import ar.com.costoclaro.producto.PrecioDtos.TipoLista;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/** Historias #22 (formación de precio) y #23 (lista de precios). */
@Service
public class PrecioServicio {

    private final ProductoRepositorio productos;
    private final PrecioProductoRepositorio precios;
    private final ParametrosCosteoRepositorio parametros;
    private final UsuarioRepositorio usuarios;
    private final AlertaServicio alertas;

    public PrecioServicio(ProductoRepositorio productos, PrecioProductoRepositorio precios,
                          ParametrosCosteoRepositorio parametros, UsuarioRepositorio usuarios,
                          AlertaServicio alertas) {
        this.productos = productos;
        this.precios = precios;
        this.parametros = parametros;
        this.usuarios = usuarios;
        this.alertas = alertas;
    }

    public List<OpcionDto> redondeos() {
        return Arrays.stream(Redondeo.values()).map(r -> new OpcionDto(r.name(), r.getDescripcion())).toList();
    }

    // ---------- Formación de precio (#22) ----------

    @Transactional(readOnly = true)
    public FormacionPrecio formacion(Long empresaId, Long productoId) {
        Producto p = buscarTerminado(empresaId, productoId);
        BigDecimal minimo = margenMinimo(empresaId);
        List<PresentacionPrecio> pres = p.getPresentaciones().stream().map(pr -> new PresentacionPrecio(pr.getId(), pr.getNombre(),
                pr.getCostoTotal(), vigente(pr))).toList();
        return new FormacionPrecio(p.getId(), p.getNombre(), p.getCodigo(), p.getMargen() != null ? p.getMargen() : minimo,
                iva(empresaId, p), minimo, pres);
    }

    /** Calcula los precios sin guardar nada (criterios 2 a 5). */
    @Transactional(readOnly = true)
    public ResultadoPrecio calcular(Long empresaId, Long productoId, DefinirPrecio d) {
        Producto p = buscarTerminado(empresaId, productoId);
        return calcular(p, presentacion(p, d.presentacionId()), d, margenMinimo(empresaId), iva(empresaId, p));
    }

    /** "Guardar como precio vigente" (criterio 6): agrega un registro al historial y lo copia en la presentación. */
    @Transactional
    public FormacionPrecio guardar(Long empresaId, Long usuarioId, Long productoId, DefinirPrecio d) {
        Producto p = buscarTerminado(empresaId, productoId);
        Presentacion pr = presentacion(p, d.presentacionId());
        ResultadoPrecio r = calcular(p, pr, d, margenMinimo(empresaId), iva(empresaId, p));
        registrar(pr, r.costoTotal(), d.margen(), d.descuentoMayorista(), d.redondeo(), r.minorista(), r.mayorista(), r.iva(),
                LocalDate.now(), usuarioId);
        alertas.evaluarMargenes(empresaId, null); // un precio nuevo puede crear o resolver una alerta de margen
        return formacion(empresaId, productoId);
    }

    @Transactional(readOnly = true)
    public List<PrecioHistorial> historial(Long empresaId, Long productoId, Long presentacionId) {
        Producto p = buscarTerminado(empresaId, productoId);
        presentacion(p, presentacionId);
        return precios.historial(presentacionId).stream().map(h -> new PrecioHistorial(h.getId(), h.getFecha(), h.getCostoTotal(),
                h.getMargen(), h.getDescuentoMayorista(), h.getRedondeo(), h.getPrecioMinorista(), h.getPrecioMayorista(),
                h.getUsuario() != null ? h.getUsuario().getNombre() : "Sistema (alta de la ficha)")).toList();
    }

    /**
     * Primer precio de las presentaciones que todavía no tienen uno: el sugerido por la ficha técnica, sin descuento
     * mayorista ni redondeo. Lo usa la ficha técnica al guardar el paso 4 (historia #20, criterio 5).
     */
    void registrarIniciales(Producto p) {
        for (Presentacion pr : p.getPresentaciones()) {
            if (pr.getFechaPrecio() == null && pr.getPrecioSugerido() != null && pr.getCostoTotal() != null) {
                registrar(pr, pr.getCostoTotal(), p.getMargen(), BigDecimal.ZERO, Redondeo.SIN, pr.getPrecioSugerido(),
                        pr.getPrecioSugerido(), p.getIva() != null ? p.getIva() : new BigDecimal("21"), LocalDate.now(), null);
            }
        }
        alertas.evaluarMargenes(p.getEmpresa().getId(), null);
    }

    /** Copia el precio vigente de otra presentación (al duplicar un producto). */
    void copiarVigente(Presentacion origen, Presentacion destino, BigDecimal iva) {
        if (origen.getFechaPrecio() == null || destino.getCostoTotal() == null) return;
        registrar(destino, destino.getCostoTotal(), origen.getMargenPrecio(), origen.getDescuentoMayorista(),
                origen.getRedondeo() != null ? origen.getRedondeo() : Redondeo.SIN, origen.getPrecioVenta(),
                origen.getPrecioMayorista() != null ? origen.getPrecioMayorista() : origen.getPrecioVenta(), iva,
                LocalDate.now(), null);
    }

    private void registrar(Presentacion pr, BigDecimal costo, BigDecimal margen, BigDecimal descuento, Redondeo redondeo,
                           BigDecimal minorista, BigDecimal mayorista, BigDecimal iva, LocalDate fecha, Long usuarioId) {
        PrecioProducto nuevo = new PrecioProducto(pr, costo, margen == null ? BigDecimal.ZERO : margen,
                descuento == null ? BigDecimal.ZERO : descuento, redondeo, minorista, mayorista, iva, fecha,
                usuarioId != null ? usuarios.getReferenceById(usuarioId) : null);
        precios.save(nuevo);
        pr.aplicarPrecio(nuevo);
    }

    private static ResultadoPrecio calcular(Producto p, Presentacion pr, DefinirPrecio d, BigDecimal minimo, BigDecimal iva) {
        BigDecimal costo = pr.getCostoTotal();
        if (costo == null) {
            throw ApiException.invalido("La presentación \"" + pr.getNombre() + "\" todavía no tiene costo: revisá la ficha técnica");
        }
        BigDecimal sinRedondeo = CalculadoraCostos.precioSugerido(costo, d.margen());
        BigDecimal minorista = CalculadoraCostos.redondearArriba(sinRedondeo, d.redondeo());
        BigDecimal mayorista = CalculadoraCostos.precioMayorista(minorista, d.descuentoMayorista(), d.redondeo());
        BigDecimal margenMin = CalculadoraCostos.margenReal(minorista, costo);
        BigDecimal margenMay = CalculadoraCostos.margenReal(mayorista, costo);
        return new ResultadoPrecio(costo, sinRedondeo, minorista, CalculadoraCostos.conIva(minorista, iva), mayorista,
                CalculadoraCostos.conIva(mayorista, iva), margenMin, margenMay, minimo, iva,
                margenMin.compareTo(minimo) < 0, margenMay.compareTo(minimo) < 0);
    }

    // ---------- Lista de precios (#23) ----------

    @Transactional(readOnly = true)
    public List<FilaLista> lista(Long empresaId, TipoLista tipo, Long categoriaId, String buscar) {
        BigDecimal minimo = margenMinimo(empresaId);
        String filtro = buscar == null ? "" : normalizar(buscar);
        List<FilaLista> filas = new ArrayList<>();
        for (Producto p : productos.findByEmpresaIdAndEstado(empresaId, EstadoProducto.ACTIVO)) {
            if (p.esSemielaborado()) continue;
            if (categoriaId != null && !p.getCategoria().getId().equals(categoriaId)) continue;
            if (!filtro.isEmpty() && !normalizar(p.getNombre() + " " + (p.getCodigo() == null ? "" : p.getCodigo())).contains(filtro)) continue;
            BigDecimal iva = iva(empresaId, p);
            for (Presentacion pr : p.getPresentaciones()) {
                BigDecimal precio = tipo == TipoLista.MAYORISTA ? pr.getPrecioMayorista() : pr.getPrecioVenta();
                if (precio == null) continue;
                BigDecimal margen = pr.getCostoTotal() == null ? null : CalculadoraCostos.margenReal(precio, pr.getCostoTotal());
                filas.add(new FilaLista(p.getId(), pr.getId(), p.getCodigo(), p.getNombre(), p.getCategoria().getId(),
                        p.getCategoria().getNombre(), pr.getNombre(), precio, CalculadoraCostos.conIva(precio, iva),
                        pr.getFechaPrecio(), margen, margen != null && margen.compareTo(minimo) < 0));
            }
        }
        filas.sort((a, b) -> {
            int c = a.producto().compareToIgnoreCase(b.producto());
            return c != 0 ? c : a.presentacion().compareToIgnoreCase(b.presentacion());
        });
        return filas;
    }

    private static final List<String> COLUMNAS = List.of("Código", "Producto", "Presentación", "Precio s/IVA ($)", "Precio c/IVA ($)", "Vigente desde");

    /** Criterio 4: Excel con logo, datos de la empresa y fecha. El aviso de margen no se exporta (criterio 5). */
    @Transactional(readOnly = true)
    public byte[] excel(Long empresaId, Membrete membrete, TipoLista tipo, Long categoriaId, String buscar) {
        List<List<Object>> filas = lista(empresaId, tipo, categoriaId, buscar).stream().map(f -> List.<Object>of(
                f.codigo() == null ? "" : f.codigo(), f.producto(), f.presentacion(), f.precioSinIva(), f.precioConIva(),
                f.vigenteDesde() == null ? "" : f.vigenteDesde())).toList();
        return ExportadorExcel.generar("Lista de precios", membrete, titulo(tipo), COLUMNAS, filas);
    }

    @Transactional(readOnly = true)
    public byte[] pdf(Long empresaId, Membrete membrete, TipoLista tipo, Long categoriaId, String buscar) {
        List<List<String>> filas = lista(empresaId, tipo, categoriaId, buscar).stream().map(f -> List.of(
                f.codigo() == null ? "" : f.codigo(), f.producto(), f.presentacion(), DocumentoPdf.pesos(f.precioSinIva()),
                DocumentoPdf.pesos(f.precioConIva()), DocumentoPdf.fecha(f.vigenteDesde()))).toList();
        DocumentoPdf doc = new DocumentoPdf(membrete, titulo(tipo))
                .subtitulo("Precios vigentes. Los precios con IVA incluyen la alícuota de cada producto.");
        if (filas.isEmpty()) {
            doc.texto("No hay productos con precio vigente.");
        } else {
            doc.tabla(COLUMNAS, new float[] { 1.3f, 3.2f, 2f, 1.5f, 1.5f, 1.4f },
                    new boolean[] { false, false, false, true, true, true }, filas);
        }
        return doc.generar();
    }

    private static String titulo(TipoLista tipo) {
        return tipo == TipoLista.MAYORISTA ? "Lista de precios mayorista" : "Lista de precios minorista";
    }

    // ---------- Auxiliares ----------

    private PrecioVigente vigente(Presentacion pr) {
        if (pr.getFechaPrecio() == null) return null;
        BigDecimal costo = pr.getCostoTotal();
        return new PrecioVigente(pr.getPrecioVenta(), pr.getPrecioMayorista(), pr.getFechaPrecio(), pr.getMargenPrecio(),
                pr.getDescuentoMayorista(), pr.getRedondeo(),
                costo == null ? null : CalculadoraCostos.margenReal(pr.getPrecioVenta(), costo),
                costo == null || pr.getPrecioMayorista() == null ? null : CalculadoraCostos.margenReal(pr.getPrecioMayorista(), costo));
    }

    private Producto buscarTerminado(Long empresaId, Long id) {
        Producto p = productos.findByIdAndEmpresaId(id, empresaId)
                .filter(x -> x.getEstado() == EstadoProducto.ACTIVO)
                .orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado"));
        if (p.esSemielaborado()) {
            throw ApiException.invalido("Los semielaborados no tienen precio de venta");
        }
        return p;
    }

    private static Presentacion presentacion(Producto p, Long presentacionId) {
        return p.getPresentaciones().stream().filter(pr -> pr.getId().equals(presentacionId)).findFirst()
                .orElseThrow(() -> ApiException.noEncontrado("Presentación no encontrada"));
    }

    private BigDecimal margenMinimo(Long empresaId) {
        return parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getMargenMinimo).orElse(new BigDecimal("20"));
    }

    private BigDecimal iva(Long empresaId, Producto p) {
        if (p.getIva() != null) return p.getIva();
        return parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getIvaDefecto).orElse(new BigDecimal("21"));
    }

    private static String normalizar(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }
}
