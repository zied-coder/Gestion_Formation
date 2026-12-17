package com.esprit.formations.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Validation des jetons Bearer recus par l'API (/api/**). Deux emetteurs de confiance :
 * <ol>
 *   <li><b>l'application</b> (POST /api/auth/login) : signature verifiee avec notre cle publique RSA ;</li>
 *   <li><b>Keycloak</b> (realm "formations") : signature verifiee avec les cles publiques publiees par Keycloak
 *       (JWKS, telechargees au premier jeton puis mises en cache : l'application demarre meme si Keycloak est arrete).</li>
 * </ol>
 * Le claim "iss" du jeton choisit le validateur ; un emetteur inconnu est refuse (401).
 * Pour chaque jeton on verifie : signature RS256, emetteur, audience "formations-api", dates exp / nbf
 * (et, pour Keycloak, qu'il s'agit bien d'un access token).
 */
@Configuration
public class JwtValidationConfig {

    private static final Logger log = LoggerFactory.getLogger(JwtValidationConfig.class);

    @Bean
    public JwtIssuerAuthenticationManagerResolver jwtAuthenticationManagerResolver(
            JwtProperties jwt, KeycloakProperties keycloak, JwtKeys keys) {

        Map<String, AuthenticationManager> parEmetteur = new LinkedHashMap<>();

        NimbusJwtDecoder local = NimbusJwtDecoder.withPublicKey(keys.publicKey())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        local.setJwtValidator(validateurs(jwt.issuer(), jwt.audience()));
        parEmetteur.put(jwt.issuer(), manager(local));

        if (keycloak.enabled()) {
            NimbusJwtDecoder kc = NimbusJwtDecoder.withJwkSetUri(keycloak.internalEndpoint("certs"))
                    .jwsAlgorithm(SignatureAlgorithm.RS256)
                    .build();
            // Keycloak distingue ses jetons par le claim "typ" : seul un access token ("Bearer") ouvre l'API,
            // jamais un ID token ("ID") ni un refresh token ("Refresh").
            OAuth2TokenValidator<Jwt> accessTokenSeulement = new JwtClaimValidator<String>("typ", "Bearer"::equals);
            kc.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                    validateurs(keycloak.issuerUri(), jwt.audience()), accessTokenSeulement));
            parEmetteur.put(keycloak.issuerUri(), manager(kc));
        }
        log.info("API JWT : emetteurs acceptes = {}", parEmetteur.keySet());
        return new JwtIssuerAuthenticationManagerResolver(parEmetteur::get);
    }

    private static OAuth2TokenValidator<Jwt> validateurs(String emetteur, String audience) {
        OAuth2TokenValidator<Jwt> aud = new JwtClaimValidator<Collection<String>>(JwtClaimNames.AUD,
                valeur -> valeur != null && valeur.contains(audience));
        return new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(emetteur), aud);
    }

    private static AuthenticationManager manager(JwtDecoder decoder) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(j -> java.util.List.copyOf(RoleClaims.toAuthorities(j.getClaims())));
        converter.setPrincipalClaimName("preferred_username");

        JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);
        provider.setJwtAuthenticationConverter(converter);
        return new ProviderManager(provider);
    }
}
