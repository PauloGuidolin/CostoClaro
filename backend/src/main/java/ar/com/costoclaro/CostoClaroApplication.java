package ar.com.costoclaro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Se excluye el usuario en memoria por defecto: la autenticación es propia, con JWT.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling // proceso diario de alertas (historia #26)
public class CostoClaroApplication {

    public static void main(String[] args) {
        SpringApplication.run(CostoClaroApplication.class, args);
    }
}
