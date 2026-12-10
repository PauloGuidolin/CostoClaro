package ar.com.costoclaro.categoria;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaProductoRepositorio extends JpaRepository<CategoriaProducto, Long> {

    List<CategoriaProducto> findByEmpresaIdOrderByNombre(Long empresaId);

    List<CategoriaProducto> findByEmpresaIdAndActivaTrueOrderByNombre(Long empresaId);

    Optional<CategoriaProducto> findByIdAndEmpresaId(Long id, Long empresaId);

    boolean existsByEmpresaIdAndNombreIgnoreCase(Long empresaId, String nombre);

    long countByEmpresaId(Long empresaId);
}
