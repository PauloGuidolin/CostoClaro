package ar.com.costoclaro.insumo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InsumoRepositorio extends JpaRepository<Insumo, Long> {

    @Query("select i from Insumo i join fetch i.unidad where i.empresa.id = :empresaId and i.tipo = :tipo and i.activo = true order by i.nombre")
    List<Insumo> listarActivos(Long empresaId, TipoInsumo tipo);

    Optional<Insumo> findByIdAndEmpresaIdAndTipo(Long id, Long empresaId, TipoInsumo tipo);

    boolean existsByEmpresaIdAndTipoAndActivoTrueAndNombreIgnoreCase(Long empresaId, TipoInsumo tipo, String nombre);

    boolean existsByUnidadId(Long unidadId);

    long countByEmpresaId(Long empresaId);

    @Query("select distinct i.categoria from Insumo i where i.empresa.id = :empresaId and i.tipo = :tipo and i.activo = true and i.categoria is not null order by i.categoria")
    List<String> categorias(Long empresaId, TipoInsumo tipo);
}
