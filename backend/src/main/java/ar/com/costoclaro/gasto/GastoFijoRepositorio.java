package ar.com.costoclaro.gasto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GastoFijoRepositorio extends JpaRepository<GastoFijo, Long> {

    List<GastoFijo> findByEmpresaIdAndPeriodoOrderByCategoriaAscConceptoAsc(Long empresaId, String periodo);

    boolean existsByEmpresaIdAndPeriodo(Long empresaId, String periodo);

    Optional<GastoFijo> findByIdAndEmpresaId(Long id, Long empresaId);

    long countByEmpresaId(Long empresaId);

    /** Último mes con gastos cargados hasta el período indicado (para la tasa de indirectos). */
    Optional<GastoFijo> findFirstByEmpresaIdAndPeriodoLessThanEqualOrderByPeriodoDesc(Long empresaId, String periodo);

    @Query("select coalesce(sum(g.monto), 0) from GastoFijo g where g.empresa.id = :empresaId and g.periodo = :periodo")
    BigDecimal total(Long empresaId, String periodo);
}
