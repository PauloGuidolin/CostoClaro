package ar.com.costoclaro.admin;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RubroRepositorio extends JpaRepository<Rubro, Long> {

    @Query("select r from Rubro r order by r.orden, r.nombre")
    List<Rubro> todos();

    @Query("select r.nombre from Rubro r where r.activo = true order by r.orden, r.nombre")
    List<String> nombresActivos();

    Optional<Rubro> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreAndActivoTrue(String nombre);

    @Query("select coalesce(max(r.orden), 0) from Rubro r")
    int ultimoOrden();
}
