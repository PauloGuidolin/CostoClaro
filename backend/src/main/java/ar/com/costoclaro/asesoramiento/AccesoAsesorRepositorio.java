package ar.com.costoclaro.asesoramiento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AccesoAsesorRepositorio extends JpaRepository<AccesoAsesor, Long> {

    List<AccesoAsesor> findByEmpresaIdOrderByFechaAltaDesc(Long empresaId);

    List<AccesoAsesor> findByAsesorIdAndEstado(Long asesorId, AccesoAsesor.Estado estado);

    Optional<AccesoAsesor> findFirstByEmpresaIdAndAsesorIdAndEstado(Long empresaId, Long asesorId, AccesoAsesor.Estado estado);

    Optional<AccesoAsesor> findByIdAndEmpresaId(Long id, Long empresaId);

    /** Historia #28, criterio 5: los accesos cuya vigencia ya pasó quedan vencidos. */
    @Modifying
    @Query("update AccesoAsesor a set a.estado = 'VENCIDO', a.fechaBaja = :ahora where a.estado = 'ACTIVO' and a.vigencia < :hoy")
    int vencerAccesos(LocalDate hoy, LocalDateTime ahora);

    /** Historia #33, criterio 5: al dar de baja a un asesor se revocan todos sus accesos. */
    @Modifying
    @Query("update AccesoAsesor a set a.estado = 'REVOCADO', a.fechaBaja = :ahora where a.estado = 'ACTIVO' and a.asesorId = :asesorId")
    int revocarDelAsesor(Long asesorId, LocalDateTime ahora);
}
