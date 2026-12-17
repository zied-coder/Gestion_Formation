package com.esprit.formations.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Jetons JWT emis par l'application elle-meme ({@code POST /api/auth/login}).
 *
 * @param issuer      valeur du claim "iss" (identifie l'emetteur local)
 * @param audience    valeur du claim "aud" : l'API n'accepte que les jetons qui lui sont destines
 * @param expiration  duree de validite d'un jeton (ex. 1h, 30m)
 * @param keyLocation dossier ou la cle RSA de signature est conservee entre deux redemarrages ;
 *                    vide = cle generee en memoire (les jetons deviennent invalides au redemarrage)
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @DefaultValue("http://localhost:8081") String issuer,
        @DefaultValue("formations-api") String audience,
        @DefaultValue("1h") Duration expiration,
        @DefaultValue("./data/jwt") String keyLocation) {
}
