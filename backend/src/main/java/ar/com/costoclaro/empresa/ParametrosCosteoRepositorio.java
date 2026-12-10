package ar.com.costoclaro.empresa;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametrosCosteoRepositorio extends JpaRepository<ParametrosCosteo, Long> {

    Optional<ParametrosCosteo> findByEmpresaId(Long empresaId);
}
