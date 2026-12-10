package ar.com.costoclaro.insumo;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PrecioInsumoRepositorio extends JpaRepository<PrecioInsumo, Long> {

    /** Historial desde una fecha, del más reciente al más antiguo. */
    @Query("select p from PrecioInsumo p left join fetch p.usuario where p.insumo.id = :insumoId and p.fecha >= :desde order by p.fecha desc, p.id desc")
    List<PrecioInsumo> historial(Long insumoId, LocalDate desde);

    /** Precio vigente a una fecha (el último registrado hasta ese día). */
    java.util.Optional<PrecioInsumo> findFirstByInsumoIdAndFechaLessThanEqualOrderByFechaDescIdDesc(Long insumoId, LocalDate fecha);

    /** Primer precio registrado desde una fecha. */
    java.util.Optional<PrecioInsumo> findFirstByInsumoIdAndFechaGreaterThanEqualOrderByFechaAscIdAsc(Long insumoId, LocalDate fecha);
}
