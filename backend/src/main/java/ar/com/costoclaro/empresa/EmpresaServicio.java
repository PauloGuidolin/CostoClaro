package ar.com.costoclaro.empresa;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.admin.RubroRepositorio;
import ar.com.costoclaro.comun.Catalogos;
import ar.com.costoclaro.comun.Membrete;
import java.time.LocalDate;
import java.util.Set;
import ar.com.costoclaro.empresa.EmpresaDtos.EditarEmpresa;
import ar.com.costoclaro.empresa.EmpresaDtos.EmpresaDto;
import ar.com.costoclaro.empresa.EmpresaDtos.ParametrosDto;
import ar.com.costoclaro.producto.CosteoServicio;
import ar.com.costoclaro.auditoria.AuditoriaServicio;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class EmpresaServicio {

    private final EmpresaRepositorio empresas;
    private final ParametrosCosteoRepositorio parametros;
    private final CosteoServicio costeo;

    private final RubroRepositorio rubros;
    private final AuditoriaServicio auditoria;

    public EmpresaServicio(EmpresaRepositorio empresas, ParametrosCosteoRepositorio parametros, CosteoServicio costeo,
                           RubroRepositorio rubros, AuditoriaServicio auditoria) {
        this.rubros = rubros;
        this.auditoria = auditoria;
        this.empresas = empresas;
        this.parametros = parametros;
        this.costeo = costeo;
    }

    @Transactional(readOnly = true)
    public EmpresaDto obtener(Long empresaId) {
        return EmpresaDto.de(buscar(empresaId));
    }

    @Transactional
    public EmpresaDto editar(Long empresaId, EditarEmpresa d) {
        // Se acepta el rubro actual aunque el administrador del sistema lo haya dado de baja
        if (!d.rubro().equals(buscar(empresaId).getRubro()) && !rubros.existsByNombreAndActivoTrue(d.rubro())) {
            throw ApiException.invalido("El rubro seleccionado no es válido");
        }
        if (!Catalogos.CONDICIONES_IVA.contains(d.condicionIva())) {
            throw ApiException.invalido("La condición frente al IVA no es válida");
        }
        Empresa e = buscar(empresaId);
        e.setRazonSocial(d.razonSocial().trim());
        e.setRubro(d.rubro());
        e.setCondicionIva(d.condicionIva());
        e.setDomicilio(d.domicilio());
        e.setLocalidad(d.localidad().trim());
        e.setParticipaIndicadores(d.participaIndicadores());
        return EmpresaDto.de(e);
    }

    @Transactional(readOnly = true)
    public ParametrosDto obtenerParametros(Long empresaId) {
        return ParametrosDto.de(buscarParametros(empresaId));
    }

    /** Al guardar se recalculan todos los productos y cada valor modificado queda en la auditoría (criterios 4 y 5). */
    @Transactional
    public ParametrosDto editarParametros(Long empresaId, ParametrosDto d) {
        ParametrosCosteo p = buscarParametros(empresaId);
        Map<String, String> antes = valoresLegibles(ParametrosDto.de(p));
        p.setPrecioKwh(d.precioKwh());
        p.setPrecioM3Gas(d.precioM3Gas());
        p.setIvaDefecto(d.ivaDefecto());
        p.setMargenMinimo(d.margenMinimo());
        p.setHorasMoMes(d.horasMoMes());
        p.setDiasDesactualizado(d.diasDesactualizado());
        p.setCriterioProrrateo(d.criterioProrrateo());
        parametros.flush();
        auditoria.registrarCambios(empresaId, AuditoriaServicio.PARAMETROS, "Modificación", antes, valoresLegibles(ParametrosDto.de(p)));
        costeo.recalcularEmpresa(empresaId, "por el cambio de los parámetros de costeo");
        return ParametrosDto.de(p);
    }

    /** Nombre del parámetro → valor como lo ve el usuario, para el registro de auditoría. */
    private static Map<String, String> valoresLegibles(ParametrosDto d) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Precio energía eléctrica", "$ " + numero(d.precioKwh()) + " por kWh");
        m.put("Precio gas natural", "$ " + numero(d.precioM3Gas()) + " por m³");
        m.put("IVA por defecto", numero(d.ivaDefecto()) + " %");
        m.put("Margen mínimo aceptable", numero(d.margenMinimo()) + " %");
        m.put("Horas de mano de obra mensuales", numero(d.horasMoMes()) + " h");
        m.put("Precio desactualizado después de", d.diasDesactualizado() + " días");
        m.put("Criterio de prorrateo de gastos fijos", d.criterioProrrateo() == ParametrosCosteo.CriterioProrrateo.HORAS_MO
                ? "Por horas de mano de obra directa" : "Por unidades producidas");
        return m;
    }

    private static String numero(BigDecimal v) {
        return v == null ? "" : v.stripTrailingZeros().toPlainString();
    }

    // ---------- Logo y membrete de los documentos exportados ----------

    private static final Set<String> TIPOS_LOGO = Set.of("image/png", "image/jpeg");
    private static final int MAX_LOGO = 512 * 1024;

    @Transactional
    public EmpresaDto guardarLogo(Long empresaId, byte[] datos, String tipo) {
        if (datos == null || datos.length == 0) {
            throw ApiException.invalido("Elegí una imagen");
        }
        if (tipo == null || !TIPOS_LOGO.contains(tipo)) {
            throw ApiException.invalido("El logo tiene que ser una imagen PNG o JPG");
        }
        if (datos.length > MAX_LOGO) {
            throw ApiException.invalido("El logo no puede pesar más de 512 KB");
        }
        Empresa e = buscar(empresaId);
        e.setLogo(datos, tipo);
        return EmpresaDto.de(e);
    }

    @Transactional
    public EmpresaDto quitarLogo(Long empresaId) {
        Empresa e = buscar(empresaId);
        e.setLogo(null, null);
        return EmpresaDto.de(e);
    }

    /** Logo de la empresa, o null si no cargó uno. */
    @Transactional(readOnly = true)
    public EmpresaDtos.Logo logo(Long empresaId) {
        Empresa e = buscar(empresaId);
        return e.getLogo() == null ? null : new EmpresaDtos.Logo(e.getLogo(), e.getLogoTipo());
    }

    /** Encabezado de los PDF y Excel con los datos de la empresa y la fecha de emisión. */
    @Transactional(readOnly = true)
    public Membrete membrete(Long empresaId) {
        Empresa e = buscar(empresaId);
        String domicilio = e.getDomicilio() == null || e.getDomicilio().isBlank()
                ? e.getLocalidad() : e.getDomicilio() + ", " + e.getLocalidad();
        return new Membrete(e.getRazonSocial(), e.getCuit(), e.getCondicionIva(), domicilio, e.getLogo(), LocalDate.now());
    }

    private Empresa buscar(Long id) {
        return empresas.findById(id).orElseThrow(() -> ApiException.noEncontrado("Empresa no encontrada"));
    }

    private ParametrosCosteo buscarParametros(Long empresaId) {
        return parametros.findByEmpresaId(empresaId)
                .orElseGet(() -> parametros.save(new ParametrosCosteo(buscar(empresaId))));
    }
}
