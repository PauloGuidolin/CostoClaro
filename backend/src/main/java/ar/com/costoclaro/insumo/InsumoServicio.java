package ar.com.costoclaro.insumo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.comun.ExportadorExcel;
import ar.com.costoclaro.comun.OpcionDto;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.insumo.InsumoDtos.AjusteMasivo;
import ar.com.costoclaro.insumo.InsumoDtos.FilaAjuste;
import ar.com.costoclaro.insumo.InsumoDtos.GuardarEnvase;
import ar.com.costoclaro.insumo.InsumoDtos.GuardarInsumo;
import ar.com.costoclaro.insumo.InsumoDtos.Historial;
import ar.com.costoclaro.insumo.InsumoDtos.InsumoDto;
import ar.com.costoclaro.insumo.InsumoDtos.PrecioDto;
import ar.com.costoclaro.insumo.InsumoDtos.TipoAjuste;
import ar.com.costoclaro.insumo.InsumoDtos.VistaPreviaAjuste;
import ar.com.costoclaro.alerta.AlertaServicio;
import ar.com.costoclaro.producto.CosteoServicio;
import ar.com.costoclaro.producto.ProductoRepositorio;
import ar.com.costoclaro.unidad.Magnitud;
import ar.com.costoclaro.unidad.UnidadMedida;
import ar.com.costoclaro.unidad.UnidadMedidaRepositorio;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/**
 * Historias #8 (página de insumos), #9 (alta y edición), #10 (historial de precios) y #12 (envases).
 * Todas las operaciones se filtran por la empresa del usuario autenticado.
 */
@Service
public class InsumoServicio {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InsumoRepositorio insumos;
    private final PrecioInsumoRepositorio precios;
    private final UnidadMedidaRepositorio unidades;
    private final EmpresaRepositorio empresas;
    private final ParametrosCosteoRepositorio parametros;
    private final UsuarioRepositorio usuarios;
    private final ProductoRepositorio productos;
    private final CosteoServicio costeo;
    private final AlertaServicio alertas;

    public InsumoServicio(InsumoRepositorio insumos, PrecioInsumoRepositorio precios, UnidadMedidaRepositorio unidades,
                          EmpresaRepositorio empresas, ParametrosCosteoRepositorio parametros, UsuarioRepositorio usuarios,
                          ProductoRepositorio productos, CosteoServicio costeo,
                          AlertaServicio alertas) {
        this.insumos = insumos;
        this.precios = precios;
        this.unidades = unidades;
        this.empresas = empresas;
        this.parametros = parametros;
        this.usuarios = usuarios;
        this.productos = productos;
        this.costeo = costeo;
        this.alertas = alertas;
    }

    /** Recalcula los productos y actualiza las alertas de margen y de precios desactualizados (historia #26). */
    private void recalcular(Long empresaId, String causa) {
        insumos.flush();
        costeo.recalcularEmpresa(empresaId, causa);
        alertas.evaluarPreciosDesactualizados(empresaId);
    }

    private static String causa(String nombre, BigDecimal anterior, BigDecimal nuevo) {
        if (anterior != null && nuevo.compareTo(anterior) > 0) return "por el aumento de " + nombre;
        return "por el cambio de precio de " + nombre;
    }

    // ---------- Consultas ----------

    @Transactional(readOnly = true)
    public List<InsumoDto> listar(Long empresaId, TipoInsumo tipo) {
        int dias = diasDesactualizado(empresaId);
        return insumos.listarActivos(empresaId, tipo).stream().map(i -> InsumoDto.de(i, dias)).toList();
    }

    @Transactional(readOnly = true)
    public List<String> categorias(Long empresaId) {
        return insumos.categorias(empresaId, TipoInsumo.INSUMO);
    }

    public List<OpcionDto> tiposEnvase() {
        return Arrays.stream(TipoEnvase.values()).map(t -> new OpcionDto(t.name(), t.getDescripcion())).toList();
    }

    /** Historial de precios de los últimos {@code meses} meses (0 = todo), del más reciente al más antiguo. */
    @Transactional(readOnly = true)
    public Historial historial(Long empresaId, TipoInsumo tipo, Long id, int meses) {
        Insumo i = buscar(empresaId, tipo, id);
        LocalDate desde = meses > 0 ? LocalDate.now().minusMonths(meses) : LocalDate.of(1900, 1, 1);
        List<PrecioDto> lista = precios.historial(id, desde).stream().map(PrecioDto::de).toList();
        return new Historial(i.getId(), i.getNombre(), i.getUnidad().getSimbolo(), lista);
    }

    // ---------- Insumos ----------

    @Transactional
    public InsumoDto crearInsumo(Long empresaId, Long usuarioId, GuardarInsumo d) {
        String nombre = d.nombre().trim();
        validarNombreLibre(empresaId, TipoInsumo.INSUMO, nombre);
        Insumo i = new Insumo(empresas.getReferenceById(empresaId), TipoInsumo.INSUMO);
        copiarInsumo(i, d);
        registrarPrecio(i, d.precioCompra(), precioUnitario(d.precioCompra(), d.cantidadPorCompra()), d.fechaPrecio(), usuarioId);
        return InsumoDto.de(i, diasDesactualizado(empresaId));
    }

    @Transactional
    public InsumoDto editarInsumo(Long empresaId, Long usuarioId, Long id, GuardarInsumo d) {
        Insumo i = buscar(empresaId, TipoInsumo.INSUMO, id);
        String nombre = d.nombre().trim();
        if (!i.getNombre().equalsIgnoreCase(nombre)) {
            validarNombreLibre(empresaId, TipoInsumo.INSUMO, nombre);
        }
        copiarInsumo(i, d);
        BigDecimal unitario = precioUnitario(d.precioCompra(), d.cantidadPorCompra());
        if (cambioPrecio(i, d.precioCompra(), unitario, d.fechaPrecio())) {
            BigDecimal anterior = i.getPrecioUnitario();
            registrarPrecio(i, d.precioCompra(), unitario, d.fechaPrecio(), usuarioId);
            recalcular(empresaId, causa(i.getNombre(), anterior, unitario)); // historia #9, criterio 6
        }
        return InsumoDto.de(i, diasDesactualizado(empresaId));
    }

    // ---------- Envases ----------

    @Transactional
    public InsumoDto crearEnvase(Long empresaId, Long usuarioId, GuardarEnvase d) {
        String nombre = d.nombre().trim();
        validarNombreLibre(empresaId, TipoInsumo.ENVASE, nombre);
        Insumo e = new Insumo(empresas.getReferenceById(empresaId), TipoInsumo.ENVASE);
        PrecioEnvase p = precioEnvase(d);
        copiarEnvase(e, d);
        registrarPrecio(e, p.empaque(), p.unitario(), d.fechaPrecio(), usuarioId);
        return InsumoDto.de(e, diasDesactualizado(empresaId));
    }

    @Transactional
    public InsumoDto editarEnvase(Long empresaId, Long usuarioId, Long id, GuardarEnvase d) {
        Insumo e = buscar(empresaId, TipoInsumo.ENVASE, id);
        String nombre = d.nombre().trim();
        if (!e.getNombre().equalsIgnoreCase(nombre)) {
            validarNombreLibre(empresaId, TipoInsumo.ENVASE, nombre);
        }
        PrecioEnvase p = precioEnvase(d);
        copiarEnvase(e, d);
        if (cambioPrecio(e, p.empaque(), p.unitario(), d.fechaPrecio())) {
            BigDecimal anterior = e.getPrecioUnitario();
            registrarPrecio(e, p.empaque(), p.unitario(), d.fechaPrecio(), usuarioId);
            recalcular(empresaId, causa(e.getNombre(), anterior, p.unitario())); // historia #12, criterio 4
        }
        return InsumoDto.de(e, diasDesactualizado(empresaId));
    }

    // ---------- Baja ----------

    /**
     * Baja lógica. No se permite si el insumo o envase está en una receta o presentación de un producto, y se listan
     * los productos que lo usan (historia #8, criterio 6 y #12, criterio 5).
     */
    @Transactional
    public void darDeBaja(Long empresaId, TipoInsumo tipo, Long id) {
        Insumo i = buscar(empresaId, tipo, id);
        List<String> usan = tipo == TipoInsumo.INSUMO ? productos.productosQueUsanInsumo(id) : productos.presentacionesQueUsanEnvase(id);
        if (!usan.isEmpty()) {
            throw ApiException.invalido("No se puede dar de baja: lo usan " + usan.size() + " producto(s): " + String.join(", ", usan));
        }
        i.setActivo(false);
    }

    // ---------- Actualización masiva (historia #11) ----------

    /**
     * Calcula precio actual, nuevo y variación de cada insumo o envase seleccionado, sin guardar nada (criterios 3, 4 y 6).
     * La historia #11 habla de insumos; se aplica igual a los envases.
     */
    @Transactional(readOnly = true)
    public VistaPreviaAjuste vistaPrevia(Long empresaId, TipoInsumo tipo, AjusteMasivo d) {
        List<Insumo> seleccion = seleccionados(empresaId, tipo, d.ids());
        List<FilaAjuste> filas = new ArrayList<>();
        int conError = 0;
        for (Insumo i : seleccion) {
            BigDecimal nuevo = aplicarAjuste(i.getPrecioUnitario(), d.tipo(), d.valor());
            String error = null;
            if (nuevo.signum() <= 0) {
                error = "El precio quedaría en cero o negativo";
            } else if (d.fecha().isBefore(i.getFechaPrecio())) {
                error = "Su precio vigente es del " + i.getFechaPrecio().format(FECHA);
            }
            if (error != null) conError++;
            BigDecimal variacion = i.getPrecioUnitario().signum() == 0 ? BigDecimal.ZERO
                    : nuevo.subtract(i.getPrecioUnitario()).multiply(new BigDecimal("100"))
                            .divide(i.getPrecioUnitario(), 1, RoundingMode.HALF_UP);
            filas.add(new FilaAjuste(i.getId(), i.getNombre(), i.getUnidad().getSimbolo(), i.getPrecioUnitario(),
                    nuevo, variacion, error));
        }
        String nombre = tipo == TipoInsumo.INSUMO ? "insumo" : "envase";
        String mensaje = conError == 0 ? null
                : conError == 1 ? "Hay 1 " + nombre + " con un problema. Revisá la tabla antes de continuar."
                : "Hay " + conError + " " + nombre + "s con problemas. Revisá la tabla antes de continuar.";
        java.util.Map<Long, BigDecimal> nuevos = new java.util.HashMap<>();
        filas.stream().filter(f -> f.error() == null).forEach(f -> nuevos.put(f.id(), f.precioNuevo()));
        CosteoServicio.Impacto impacto = costeo.impacto(empresaId, nuevos);
        return new VistaPreviaAjuste(filas, impacto.productosAfectados(), impacto.productosBajoMargen(), conError == 0, mensaje);
    }

    /** Registra un precio nuevo en el historial de cada insumo seleccionado (criterio 5). */
    @Transactional
    public int aplicarAjuste(Long empresaId, Long usuarioId, TipoInsumo tipo, AjusteMasivo d) {
        VistaPreviaAjuste previa = vistaPrevia(empresaId, tipo, d);
        if (!previa.valido()) {
            throw ApiException.invalido(previa.mensaje());
        }
        for (Insumo i : seleccionados(empresaId, tipo, d.ids())) {
            BigDecimal unitario = aplicarAjuste(i.getPrecioUnitario(), d.tipo(), d.valor());
            BigDecimal compra = unitario.multiply(i.getCantidadPorCompra()).setScale(2, RoundingMode.HALF_UP);
            registrarPrecio(i, compra, unitario, d.fecha(), usuarioId);
        }
        recalcular(empresaId, "por la actualización masiva de precios de " + (tipo == TipoInsumo.ENVASE ? "envases" : "insumos"));
        return previa.filas().size();
    }

    private List<Insumo> seleccionados(Long empresaId, TipoInsumo tipo, List<Long> ids) {
        Set<Long> pedidos = new HashSet<>(ids);
        List<Insumo> lista = insumos.listarActivos(empresaId, tipo).stream()
                .filter(i -> pedidos.contains(i.getId())).toList();
        if (lista.size() != pedidos.size()) {
            throw ApiException.invalido(tipo == TipoInsumo.INSUMO
                    ? "Alguno de los insumos seleccionados no existe o fue dado de baja"
                    : "Alguno de los envases seleccionados no existe o fue dado de baja");
        }
        return lista;
    }

    /** Nuevo precio por unidad de uso: porcentaje sobre el actual o monto fijo sumado (puede ser negativo). */
    static BigDecimal aplicarAjuste(BigDecimal actual, TipoAjuste tipo, BigDecimal valor) {
        BigDecimal nuevo = tipo == TipoAjuste.PORCENTAJE
                ? actual.multiply(BigDecimal.ONE.add(valor.divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP)))
                : actual.add(valor);
        return nuevo.setScale(2, RoundingMode.HALF_UP);
    }

    // ---------- Exportación ----------

    @Transactional(readOnly = true)
    public byte[] exportar(Long empresaId, TipoInsumo tipo, List<Long> ids) {
        Set<Long> pedidos = new HashSet<>(ids);
        int dias = diasDesactualizado(empresaId);
        List<InsumoDto> filas = insumos.listarActivos(empresaId, tipo).stream()
                .filter(i -> pedidos.contains(i.getId()))
                .map(i -> InsumoDto.de(i, dias)).toList();
        // Respeta el orden en que el usuario ve la tabla
        List<InsumoDto> ordenadas = new ArrayList<>(filas);
        List<Long> orden = new ArrayList<>(ids);
        ordenadas.sort((a, b) -> Integer.compare(orden.indexOf(a.id()), orden.indexOf(b.id())));

        if (tipo == TipoInsumo.INSUMO) {
            return ExportadorExcel.generar("Insumos",
                    List.of("Insumo", "Categoría", "Unidad", "Unidad de compra", "Precio de compra ($)",
                            "Precio por unidad ($)", "Merma (%)", "Proveedor", "Últ. actualización", "Estado"),
                    ordenadas.stream().map(i -> Arrays.<Object>asList(i.nombre(), i.categoria(), i.unidadSimbolo(),
                            i.unidadCompra(), i.precioCompra(), i.precioUnitario(), i.merma(), i.proveedor(),
                            i.fechaPrecio(), i.desactualizado() ? "Desactualizado" : "Al día")).toList());
        }
        return ExportadorExcel.generar("Envases",
                List.of("Envase", "Tipo", "Unidad", "Precio unitario ($)", "Unidades por empaque", "Proveedor",
                        "Últ. actualización", "Estado"),
                ordenadas.stream().map(i -> Arrays.<Object>asList(i.nombre(), i.tipoEnvaseDescripcion(), i.unidadSimbolo(),
                        i.precioUnitario(), i.cantidadPorCompra(), i.proveedor(), i.fechaPrecio(),
                        i.desactualizado() ? "Desactualizado" : "Al día")).toList());
    }

    @Transactional(readOnly = true)
    public byte[] exportarHistorial(Long empresaId, TipoInsumo tipo, Long id, int meses) {
        Historial h = historial(empresaId, tipo, id, meses);
        return ExportadorExcel.generar("Historial",
                List.of("Fecha", "Precio de compra ($)", "Precio por " + h.unidadSimbolo() + " ($)", "Registrado por"),
                h.precios().stream().map(p -> Arrays.<Object>asList(p.fecha(), p.precioCompra(), p.precioUnitario(),
                        p.usuario())).toList());
    }

    // ---------- Auxiliares ----------

    private Insumo buscar(Long empresaId, TipoInsumo tipo, Long id) {
        return insumos.findByIdAndEmpresaIdAndTipo(id, empresaId, tipo)
                .filter(Insumo::isActivo)
                .orElseThrow(() -> ApiException.noEncontrado(tipo == TipoInsumo.INSUMO ? "Insumo no encontrado" : "Envase no encontrado"));
    }

    private void validarNombreLibre(Long empresaId, TipoInsumo tipo, String nombre) {
        if (insumos.existsByEmpresaIdAndTipoAndActivoTrueAndNombreIgnoreCase(empresaId, tipo, nombre)) {
            throw ApiException.conflicto(tipo == TipoInsumo.INSUMO ? "Ya existe un insumo con ese nombre" : "Ya existe un envase con ese nombre");
        }
    }

    private void copiarInsumo(Insumo i, GuardarInsumo d) {
        UnidadMedida unidad = unidades.findById(d.unidadId())
                .orElseThrow(() -> ApiException.invalido("La unidad de medida no es válida"));
        i.setNombre(d.nombre().trim());
        i.setCategoria(d.categoria().trim());
        i.setUnidad(unidad);
        i.setUnidadCompra(d.unidadCompra().trim());
        i.setCantidadPorCompra(d.cantidadPorCompra());
        i.setMerma(d.merma());
        i.setProveedor(vacioANull(d.proveedor()));
    }

    private void copiarEnvase(Insumo e, GuardarEnvase d) {
        UnidadMedida unidad = unidades.findBySimbolo(Magnitud.CANTIDAD.getSimboloBase())
                .orElseThrow(() -> ApiException.invalido("Falta la unidad base de cantidad (u)"));
        e.setNombre(d.nombre().trim());
        e.setTipoEnvase(d.tipoEnvase());
        e.setUnidad(unidad);
        e.setUnidadCompra("Empaque x " + d.unidadesPorEmpaque().stripTrailingZeros().toPlainString());
        e.setCantidadPorCompra(d.unidadesPorEmpaque());
        e.setMerma(BigDecimal.ZERO);
        e.setProveedor(vacioANull(d.proveedor()));
    }

    /** Ejemplo de la propuesta: cajón de 20 kg a $ 18.000 → $ 900/kg. */
    static BigDecimal precioUnitario(BigDecimal precioCompra, BigDecimal cantidadPorCompra) {
        return precioCompra.divide(cantidadPorCompra, 4, RoundingMode.HALF_UP);
    }

    record PrecioEnvase(BigDecimal empaque, BigDecimal unitario) {
    }

    /**
     * Precio del empaque y por unidad de un envase. Si se informó el precio del pack (ej. 50 u a $ 7.000) se divide
     * ($ 140 c/u); si no, el del empaque es el unitario por la cantidad.
     */
    static PrecioEnvase precioEnvase(GuardarEnvase d) {
        if (d.precioEmpaque() != null) {
            BigDecimal empaque = d.precioEmpaque().setScale(2, RoundingMode.HALF_UP);
            return new PrecioEnvase(empaque, precioUnitario(empaque, d.unidadesPorEmpaque()));
        }
        if (d.precioUnitario() == null) {
            throw ApiException.campos(java.util.Map.of("precioUnitario", "Ingresá el precio por unidad o por empaque"));
        }
        return new PrecioEnvase(d.precioUnitario().multiply(d.unidadesPorEmpaque()).setScale(2, RoundingMode.HALF_UP), d.precioUnitario());
    }

    private static boolean cambioPrecio(Insumo i, BigDecimal compra, BigDecimal unitario, LocalDate fecha) {
        return i.getPrecioCompra().compareTo(compra) != 0
                || i.getPrecioUnitario().compareTo(unitario) != 0
                || !Objects.equals(i.getFechaPrecio(), fecha);
    }

    /** Agrega un registro al historial (nunca sobrescribe) y lo deja como precio vigente. En un alta, guarda el insumo. */
    private void registrarPrecio(Insumo i, BigDecimal compra, BigDecimal unitario, LocalDate fecha, Long usuarioId) {
        if (i.getFechaPrecio() != null && fecha.isBefore(i.getFechaPrecio())) {
            throw ApiException.invalido("La fecha del nuevo precio no puede ser anterior a la del precio vigente ("
                    + i.getFechaPrecio().format(FECHA) + ")");
        }
        PrecioInsumo p = new PrecioInsumo(i, compra.setScale(2, RoundingMode.HALF_UP),
                unitario.setScale(4, RoundingMode.HALF_UP), fecha,
                usuarioId != null ? usuarios.getReferenceById(usuarioId) : null);
        i.aplicarPrecio(p);
        if (i.getId() == null) {
            insumos.save(i); // alta: se guarda recién ahora, ya con su primer precio
        }
        precios.save(p);
    }

    private int diasDesactualizado(Long empresaId) {
        return parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getDiasDesactualizado).orElse(60);
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
