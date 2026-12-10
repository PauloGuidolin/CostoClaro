package ar.com.costoclaro.seguridad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.usuario.Rol;
import ar.com.costoclaro.usuario.Usuario;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/**
 * En una instalación nueva (sin datos demo) crea el primer administrador del sistema a partir de las variables de
 * entorno ADMIN_EMAIL y ADMIN_PASSWORD. Si ya existe un administrador del sistema, no hace nada.
 */
@Component
@Order(0)
public class AdministradorInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);

    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public AdministradorInicial(UsuarioRepositorio usuarios, PasswordEncoder encoder,
                                @Value("${costoclaro.admin-inicial.email:}") String email,
                                @Value("${costoclaro.admin-inicial.password:}") String password) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (email.isBlank() || password.isBlank() || usuarios.countByRol(Rol.ADMIN_SISTEMA) > 0
                || usuarios.existsByEmailIgnoreCase(email.trim())) return;
        if (password.length() < 8) {
            log.warn("ADMIN_PASSWORD tiene menos de 8 caracteres: no se creó el administrador inicial");
            return;
        }
        Usuario u = new Usuario();
        u.setNombre("Administrador CostoClaro");
        u.setEmail(email.trim().toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setRol(Rol.ADMIN_SISTEMA);
        u.setOrganismo("CostoClaro");
        usuarios.save(u);
        log.info("Se creó el administrador del sistema {}", u.getEmail());
    }
}
