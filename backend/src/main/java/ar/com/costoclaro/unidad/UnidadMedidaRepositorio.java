package ar.com.costoclaro.unidad;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UnidadMedidaRepositorio extends JpaRepository<UnidadMedida, Long> {

    List<UnidadMedida> findAllByOrderByMagnitudAscFactorAsc();

    Optional<UnidadMedida> findBySimbolo(String simbolo);

    boolean existsBySimboloIgnoreCase(String simbolo);
}
