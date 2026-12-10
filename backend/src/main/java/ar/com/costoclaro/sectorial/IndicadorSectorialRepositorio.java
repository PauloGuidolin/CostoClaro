package ar.com.costoclaro.sectorial;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface IndicadorSectorialRepositorio extends JpaRepository<IndicadorSectorial, Long> {

    Optional<IndicadorSectorial> findByPeriodoAndRubro(String periodo, String rubro);

    @Query("select distinct i.periodo from IndicadorSectorial i order by i.periodo desc")
    List<String> periodos();
}
