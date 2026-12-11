package ar.com.costoclaro.seguridad;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface TokenRevocadoRepositorio extends JpaRepository<TokenRevocado, String> {

    /** Los tokens vencidos ya no sirven igual: se borran en el proceso diario. */
    @Modifying
    @Transactional
    @Query("delete from TokenRevocado t where t.vence < :ahora")
    int borrarVencidos(LocalDateTime ahora);
}
