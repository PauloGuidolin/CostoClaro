package ar.com.costoclaro.usuario;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Enlace de un solo uso enviado por email. Solo se guarda el hash SHA-256 del enlace. */
@Entity
@Table(name = "token_usuario")
public class TokenUsuario {

    public enum Tipo {
        /** Historia #3, criterios 6 y 7: vence a los 30 minutos. */
        RECUPERACION,
        /** Usuario o asesor nuevo que crea su propia contraseña: vence a los 7 días. */
        INVITACION
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tipo tipo;

    @Column(nullable = false)
    private LocalDateTime vence;

    @Column(name = "usado_en")
    private LocalDateTime usadoEn;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta = LocalDateTime.now();

    protected TokenUsuario() {
    }

    public TokenUsuario(Usuario usuario, String tokenHash, Tipo tipo, LocalDateTime vence) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.tipo = tipo;
        this.vence = vence;
    }

    public boolean vigente() {
        return usadoEn == null && vence.isAfter(LocalDateTime.now());
    }

    public void usar() {
        usadoEn = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Tipo getTipo() { return tipo; }
    public LocalDateTime getVence() { return vence; }
    public LocalDateTime getFechaAlta() { return fechaAlta; }
}
