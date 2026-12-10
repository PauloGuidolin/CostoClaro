package ar.com.costoclaro.simulador;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EscenarioRepositorio extends JpaRepository<Escenario, Long> {

    @Query("select e from Escenario e left join fetch e.usuario where e.empresaId = :empresaId order by e.fecha desc")
    List<Escenario> listar(Long empresaId);

    Optional<Escenario> findByIdAndEmpresaId(Long id, Long empresaId);

    Optional<Escenario> findByEmpresaIdAndNombreIgnoreCase(Long empresaId, String nombre);
}
