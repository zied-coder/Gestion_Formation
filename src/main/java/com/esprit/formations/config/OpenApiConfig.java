package com.esprit.formations.config;

import com.esprit.formations.security.KeycloakProperties;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation interactive de l'API : http://localhost:8081/swagger-ui.html
 * Bouton "Authorize" : coller un JWT (bearer-jwt) OU se connecter directement via Keycloak (keycloak).
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearer-jwt";
    private static final String KEYCLOAK = "keycloak";

    @Bean
    public OpenAPI openApi(KeycloakProperties keycloak) {
        Components composants = new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("Collez un access_token obtenu par POST /api/auth/login (jeton de l'application) "
                        + "ou aupres de Keycloak."));

        OpenAPI api = new OpenAPI()
                .info(new Info()
                        .title("API Gestion des formations")
                        .version("1.0.0")
                        .description("API REST securisee par JWT. Deux emetteurs de jetons sont acceptes : "
                                + "l'application (RS256, POST /api/auth/login) et Keycloak (realm \""
                                + keycloak.realm() + "\"). Roles : USER (consultation) et ADMIN (gestion)."))
                .components(composants)
                .addSecurityItem(new SecurityRequirement().addList(BEARER));

        if (keycloak.enabled()) {
            composants.addSecuritySchemes(KEYCLOAK, new SecurityScheme()
                    .type(SecurityScheme.Type.OAUTH2)
                    .description("Connexion Keycloak (Authorization Code + PKCE), client public \""
                            + keycloak.apiClientId() + "\".")
                    .flows(new OAuthFlows().authorizationCode(new OAuthFlow()
                            .authorizationUrl(keycloak.publicEndpoint("auth"))
                            .tokenUrl(keycloak.publicEndpoint("token"))
                            .scopes(new Scopes()
                                    .addString("openid", "OpenID Connect")
                                    .addString("profile", "Profil")))));
            api.addSecurityItem(new SecurityRequirement().addList(KEYCLOAK));
        }
        return api;
    }
}
