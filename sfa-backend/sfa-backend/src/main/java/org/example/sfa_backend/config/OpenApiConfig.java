package org.example.sfa_backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI sfaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("SFA Backend API")
                        .description("API de gestion de force de vente — Backend sécurisé avec Keycloak")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("SFA Casablanca")
                                .email("contact@sfa.ma"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server().url("http://localhost:8081").description("Serveur local"),
                        new Server().url("https://api.sfa.ma").description("Production")
                ))
                .addSecurityItem(new SecurityRequirement().addList("Keycloak"))
                .components(new Components()
                        .addSecuritySchemes("Keycloak", new SecurityScheme()
                                .name("Keycloak")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT token obtenu via Keycloak. Cliquer sur le cadenas et entrer: Bearer <votre_token>")));
    }
}