package ar.com.costoclaro.usuario;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TokenUsuarioRepositorio extends JpaRepository<TokenUsuario, Long> {

    Optional<TokenUsuario> findByTokenHash(String tokenHash);

    boolean existsByUsuarioIdAndTipoAndFechaAltaAfter(Long usuarioId, TokenUsuario.Tipo tipo, LocalDateTime desde);

    /** Al emitir un enlace nuevo, los anteriores del mismo tipo dejan de servir. */
    @Modifying
    @Query("update TokenUsuario t set t.usadoEn = :ahora where t.usuario.id = :usuarioId and t.tipo = :tipo and t.usadoEn is null")
    int anular(Long usuarioId, TokenUsuario.Tipo tipo, LocalDateTime ahora);
}
