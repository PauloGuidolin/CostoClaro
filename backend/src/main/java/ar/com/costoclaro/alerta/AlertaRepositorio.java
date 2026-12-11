package ar.com.costoclaro.alerta;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AlertaRepositorio extends JpaRepository<Alerta, Long> {

    List<Alerta> findByEmpresaIdOrderByFechaDescIdDesc(Long empresaId);

    /** Alertas abiertas (nuevas o leídas) de un tipo, para crear las que faltan y resolver las que ya no aplican. */
    @Query("select a from Alerta a where a.empresaId = :empresaId and a.tipo = :tipo and a.estado <> ar.com.costoclaro.alerta.EstadoAlerta.RESUELTA")
    List<Alerta> abiertas(Long empresaId, TipoAlerta tipo);

    long countByEmpresaIdAndEstado(Long empresaId, EstadoAlerta estado);

    List<Alerta> findTop5ByEmpresaIdAndEstadoOrderByFechaDescIdDesc(Long empresaId, EstadoAlerta estado);

    /** Historia #26, criterio 7: alertas abiertas creadas desde una fecha, para el resumen diario por email. */
    List<Alerta> findByEmpresaIdAndFechaAfterAndEstadoNotOrderByFechaDescIdDesc(Long empresaId, java.time.LocalDateTime desde, EstadoAlerta estado);

    java.util.Optional<Alerta> findByIdAndEmpresaId(Long id, Long empresaId);

    @Modifying
    @Query("update Alerta a set a.estado = ar.com.costoclaro.alerta.EstadoAlerta.LEIDA where a.empresaId = :empresaId and a.estado = ar.com.costoclaro.alerta.EstadoAlerta.NUEVA")
    int marcarTodasLeidas(Long empresaId);
}
