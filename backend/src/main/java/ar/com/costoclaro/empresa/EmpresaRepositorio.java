package ar.com.costoclaro.empresa;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmpresaRepositorio extends JpaRepository<Empresa, Long> {

    boolean existsByCuit(String cuit);

    Optional<Empresa> findByCuit(String cuit);
}
