package ar.com.costoclaro.comun;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Documentación de la API con OpenAPI 3 (requerimiento de mantenibilidad de la propuesta).
 * Swagger UI queda en /swagger-ui.html; para probar un endpoint, ingresar con /api/auth/login y pegar el token en
 * "Authorize".
 */
@Configuration
public class ConfiguracionOpenApi {

    @Bean
    public OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info().title("CostoClaro API")
                        .description("Sistema web de costeo de productos alimenticios para pymes de Mendoza, con módulo de "
                                + "asesoramiento del INTI Mendoza. Todas las rutas (salvo registro, login, rubros y salud) "
                                + "requieren un token JWT.")
                        .version("1.0"))
                .components(new Components().addSecuritySchemes("jwt",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("jwt"));
    }
}
