package com.esprit.formations.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Connexion au serveur Keycloak (fournisseur d'identite OpenID Connect).
 *
 * @param enabled      active le bouton "Se connecter avec Keycloak" et l'acceptation des JWT Keycloak par l'API
 * @param url          adresse de Keycloak vue par le NAVIGATEUR (ex. http://localhost:8180)
 * @param internalUrl  adresse de Keycloak vue par l'APPLICATION (differente seulement dans Docker, ex. http://keycloak:8080)
 * @param realm        nom du realm Keycloak
 * @param clientId     client confidentiel utilise par l'interface web
 * @param clientSecret secret de ce client
 * @param apiClientId  client public utilise par Swagger UI / Postman pour obtenir un jeton
 */
@ConfigurationProperties(prefix = "app.keycloak")
public record KeycloakProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("http://localhost:8180") String url,
        String internalUrl,
        @DefaultValue("formations") String realm,
        @DefaultValue("formations-web") String clientId,
        String clientSecret,
        @DefaultValue("formations-api") String apiClientId) {

    /** Emetteur attendu dans le claim "iss" des jetons Keycloak. */
    public String issuerUri() {
        return trim(url) + "/realms/" + realm;
    }

    /** Points d'acces OpenID Connect appeles par le navigateur (page de connexion, deconnexion). */
    public String publicEndpoint(String path) {
        return issuerUri() + "/protocol/openid-connect/" + path;
    }

    /** Points d'acces OpenID Connect appeles directement par le serveur (jeton, cles publiques, userinfo). */
    public String internalEndpoint(String path) {
        String base = internalUrl == null || internalUrl.isBlank() ? url : internalUrl;
        return trim(base) + "/realms/" + realm + "/protocol/openid-connect/" + path;
    }

    private static String trim(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }
}
