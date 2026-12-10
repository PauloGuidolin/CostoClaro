package ar.com.costoclaro.manoobra;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.manoobra.PuestoDtos.GuardarPuesto;
import ar.com.costoclaro.manoobra.PuestoDtos.PuestoDto;
import ar.com.costoclaro.producto.CosteoServicio;
import ar.com.costoclaro.producto.ProductoRepositorio;

/** Historia #13: puestos de mano de obra y su costo hora. */
@Service
public class PuestoServicio {

    private final PuestoRepositorio puestos;
    private final EmpresaRepositorio empresas;
    private final ProductoRepositorio productos;
    private final CosteoServicio costeo;

    public PuestoServicio(PuestoRepositorio puestos, EmpresaRepositorio empresas, ProductoRepositorio productos,
                          CosteoServicio costeo) {
        this.puestos = puestos;
        this.empresas = empresas;
        this.productos = productos;
        this.costeo = costeo;
    }

    @Transactional(readOnly = true)
    public List<PuestoDto> listar(Long empresaId, boolean verSueldos) {
        return puestos.findByEmpresaIdAndActivoTrueOrderByNombre(empresaId).stream()
                .map(p -> PuestoDto.de(p, verSueldos)).toList();
    }

    @Transactional
    public PuestoDto crear(Long empresaId, GuardarPuesto d) {
        String nombre = d.nombre().trim();
        if (puestos.existsByEmpresaIdAndActivoTrueAndNombreIgnoreCase(empresaId, nombre)) {
            throw ApiException.conflicto("Ya existe un puesto con ese nombre");
        }
        Puesto p = new Puesto(empresas.getReferenceById(empresaId));
        copiar(p, d);
        return PuestoDto.de(puestos.save(p), true);
    }

    /** Recalcula los productos cuyas recetas usan este puesto (historia #13, criterio 5). */
    @Transactional
    public PuestoDto editar(Long empresaId, Long id, GuardarPuesto d) {
        Puesto p = buscar(empresaId, id);
        String nombre = d.nombre().trim();
        if (!p.getNombre().equalsIgnoreCase(nombre) && puestos.existsByEmpresaIdAndActivoTrueAndNombreIgnoreCase(empresaId, nombre)) {
            throw ApiException.conflicto("Ya existe un puesto con ese nombre");
        }
        copiar(p, d);
        puestos.flush();
        costeo.recalcularEmpresa(empresaId, "por el cambio del costo hora de " + p.getNombre());
        return PuestoDto.de(p, true);
    }

    /** Baja lógica; no se permite si el puesto está en una receta (lista los productos que lo usan). */
    @Transactional
    public void darDeBaja(Long empresaId, Long id) {
        Puesto p = buscar(empresaId, id);
        List<String> usan = productos.productosQueUsanPuesto(id);
        if (!usan.isEmpty()) {
            throw ApiException.invalido("No se puede dar de baja: lo usan " + usan.size() + " producto(s): " + String.join(", ", usan));
        }
        p.setActivo(false);
    }

    private Puesto buscar(Long empresaId, Long id) {
        return puestos.findByIdAndEmpresaIdAndActivoTrue(id, empresaId)
                .orElseThrow(() -> ApiException.noEncontrado("Puesto no encontrado"));
    }

    private static void copiar(Puesto p, GuardarPuesto d) {
        p.setNombre(d.nombre().trim());
        p.setCostoDirecto(d.costoDirecto());
        if (d.costoDirecto()) {
            if (d.costoHora() == null) {
                throw ApiException.campos(Map.of("costoHora", "Este campo es obligatorio"));
            }
            p.setSueldoBruto(null);
            p.setCargasSociales(null);
            p.setHorasMensuales(null);
            p.setCostoHora(d.costoHora());
            return;
        }
        Map<String, String> faltan = new LinkedHashMap<>();
        if (d.sueldoBruto() == null) faltan.put("sueldoBruto", "Este campo es obligatorio");
        if (d.cargasSociales() == null) faltan.put("cargasSociales", "Este campo es obligatorio");
        if (d.horasMensuales() == null) faltan.put("horasMensuales", "Este campo es obligatorio");
        if (!faltan.isEmpty()) {
            throw ApiException.campos(faltan);
        }
        p.setSueldoBruto(d.sueldoBruto());
        p.setCargasSociales(d.cargasSociales());
        p.setHorasMensuales(d.horasMensuales());
        p.setCostoHora(CalculadoraCostos.costoHora(d.sueldoBruto(), d.cargasSociales(), d.horasMensuales()));
    }
}
