package ar.com.costoclaro.seguridad;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Token de una sesión cerrada (historia #4, criterio 5). Se conserva solo hasta su vencimiento. */
@Entity
@Table(name = "token_revocado")
public class TokenRevocado {

    @Id
    private String jti;

    @Column(nullable = false)
    private LocalDateTime vence;

    protected TokenRevocado() {
    }

    public TokenRevocado(String jti, LocalDateTime vence) {
        this.jti = jti;
        this.vence = vence;
    }

    public String getJti() { return jti; }
    public LocalDateTime getVence() { return vence; }
}
