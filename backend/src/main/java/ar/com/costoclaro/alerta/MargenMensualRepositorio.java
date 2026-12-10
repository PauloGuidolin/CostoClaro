package ar.com.costoclaro.alerta;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MargenMensualRepositorio extends JpaRepository<MargenMensual, Long> {

    Optional<MargenMensual> findByEmpresaIdAndPeriodo(Long empresaId, String periodo);
}
