package ar.com.costoclaro.unidad;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.insumo.InsumoRepositorio;
import ar.com.costoclaro.unidad.UnidadMedidaDtos.GuardarUnidad;
import ar.com.costoclaro.unidad.UnidadMedidaDtos.ResultadoConversion;
import ar.com.costoclaro.unidad.UnidadMedidaDtos.UnidadDto;

/** Historia #34: unidades de medida y conversiones. */
@Service
public class UnidadMedidaServicio {

    private final UnidadMedidaRepositorio unidades;
    private final InsumoRepositorio insumos;

    public UnidadMedidaServicio(UnidadMedidaRepositorio unidades, InsumoRepositorio insumos) {
        this.unidades = unidades;
        this.insumos = insumos;
    }

    @Transactional(readOnly = true)
    public List<UnidadDto> listar() {
        return unidades.findAllByOrderByMagnitudAscFactorAsc().stream().map(UnidadDto::de).toList();
    }

    @Transactional
    public UnidadDto crear(GuardarUnidad d) {
        String simbolo = d.simbolo().trim();
        if (unidades.existsBySimboloIgnoreCase(simbolo)) {
            throw ApiException.conflicto("Ya existe una unidad con ese símbolo");
        }
        UnidadMedida u = new UnidadMedida();
        copiar(u, d);
        return UnidadDto.de(unidades.save(u));
    }

    @Transactional
    public UnidadDto editar(Long id, GuardarUnidad d) {
        UnidadMedida u = buscar(id);
        String simbolo = d.simbolo().trim();
        if (!u.getSimbolo().equalsIgnoreCase(simbolo) && unidades.existsBySimboloIgnoreCase(simbolo)) {
            throw ApiException.conflicto("Ya existe una unidad con ese símbolo");
        }
        if (esBase(u) && (d.magnitud() != u.getMagnitud() || d.factor().compareTo(BigDecimal.ONE) != 0
                || !simbolo.equals(u.getSimbolo()))) {
            throw ApiException.invalido("La unidad base de cada magnitud no puede cambiar de símbolo, magnitud ni factor");
        }
        if (d.magnitud() != u.getMagnitud() && insumos.existsByUnidadId(id)) {
            throw ApiException.invalido("No se puede cambiar la magnitud de una unidad que usan los insumos");
        }
        copiar(u, d);
        return UnidadDto.de(u);
    }

    @Transactional
    public void eliminar(Long id) {
        UnidadMedida u = buscar(id);
        if (esBase(u)) {
            throw ApiException.invalido("No se puede eliminar la unidad base de una magnitud");
        }
        if (insumos.existsByUnidadId(id)) {
            throw ApiException.invalido("No se puede eliminar la unidad porque la usan uno o más insumos");
        }
        unidades.delete(u);
    }

    @Transactional(readOnly = true)
    public ResultadoConversion convertir(BigDecimal cantidad, Long deId, Long aId) {
        UnidadMedida de = buscar(deId);
        UnidadMedida a = buscar(aId);
        return new ResultadoConversion(cantidad, de.getSimbolo(), ConversorUnidades.convertir(cantidad, de, a), a.getSimbolo());
    }

    UnidadMedida buscar(Long id) {
        return unidades.findById(id).orElseThrow(() -> ApiException.noEncontrado("Unidad de medida no encontrada"));
    }

    private static boolean esBase(UnidadMedida u) {
        return u.getSimbolo().equals(u.getMagnitud().getSimboloBase());
    }

    private static void copiar(UnidadMedida u, GuardarUnidad d) {
        u.setNombre(d.nombre().trim());
        u.setSimbolo(d.simbolo().trim());
        u.setMagnitud(d.magnitud());
        u.setFactor(d.factor());
    }
}
