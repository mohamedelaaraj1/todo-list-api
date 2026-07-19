package com.mohamedelaaraj.todo.config;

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

/**
 * <h2>Configuration de la documentation OpenAPI</h2>
 *
 * <p>Declare le schema de securite « bearerAuth », ce qui fait apparaitre le
 * bouton <b>Authorize</b> dans Swagger UI. L'utilisateur y colle son jeton une
 * fois, et toutes les requetes suivantes le transportent automatiquement.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Configuration
public class OpenApiConfig {

    /** Nom interne du schema de securite, reference par SecurityRequirement. */
    private static final String SECURITY_SCHEME = "bearerAuth";

    /**
     * Declare les metadonnees globales et le schema d'authentification.
     *
     * @return la specification enrichie
     */
    @Bean
    public OpenAPI todoOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Todo List API")
                        .version("1.0.0")
                        .description("""
                                API REST de gestion de taches multi-utilisateurs.

                                Authentification par jeton JWT. Pour tester :
                                1. Creez un compte via POST /api/auth/register
                                2. Copiez le champ "token" de la reponse
                                3. Cliquez sur Authorize et collez le jeton
                                """)
                        .contact(new Contact()
                                .name("Mohamed EL AARAJ")
                                .email("info@mohamedelaaraj.com")
                                .url("https://mohamedelaaraj.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))

                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Environnement local")))

                // Declare le schema : jeton JWT transmis en en-tete Authorization.
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Collez ici le jeton obtenu via /api/auth/login")))

                // Applique le schema a toutes les operations par defaut.
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
    }
}
