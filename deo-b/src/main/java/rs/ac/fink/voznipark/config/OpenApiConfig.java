package rs.ac.fink.voznipark.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// naslov i opis API-ja za Swagger UI
// samu dokumentaciju springdoc pravi automatski iz kontrolera:
//   Swagger UI:            http://localhost:8080/swagger-ui.html
//   JSON opis (OpenAPI 3): http://localhost:8080/v3/api-docs
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI vozniParkApi() {
        return new OpenAPI().info(new Info()
                .title("Vozni park API")
                .version("1.0")
                .description("Vozni park na Spring Boot + JPA (Deo B, indeks 309/2026). "
                        + "Isti REST ugovor kao rucna JAX-RS verzija (Deo A)."));
    }
}
