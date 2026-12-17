package com.esprit.formations.controller;

import com.esprit.formations.model.AppUser;
import com.esprit.formations.repository.AppUserRepository;
import com.esprit.formations.security.JwtTokenService;
import com.esprit.formations.security.RoleClaims;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;

/**
 * Page "Mon profil" : identite, roles, origine de la connexion et jeton d'acces JWT decode.
 * <ul>
 *   <li>utilisateur Keycloak : access token emis par Keycloak (renouvele automatiquement s'il a expire) ;</li>
 *   <li>utilisateur local : un JWT est emis par l'application pour pouvoir appeler l'API.</li>
 * </ul>
 */
@Controller
public class ProfilController {

    private static final Logger log = LoggerFactory.getLogger(ProfilController.class);

    private final JwtTokenService tokens;
    private final AppUserRepository users;
    private final OAuth2AuthorizedClientManager clients;
    private final ObjectMapper json;

    public ProfilController(JwtTokenService tokens, AppUserRepository users,
                            OAuth2AuthorizedClientManager clients, ObjectMapper json) {
        this.tokens = tokens;
        this.users = users;
        this.clients = clients;
        this.json = json;
    }

    /** Les trois parties d'un JWT (header.payload.signature) et leur contenu decode. */
    public record JwtView(String raw, String header, String payload, String signature,
                          String headerJson, String payloadJson, String issuer, LocalDateTime expiresAt) {
    }

    @GetMapping("/profil")
    public String profil(Authentication auth, HttpServletRequest request, HttpServletResponse response, Model model) {
        model.addAttribute("username", auth.getName());
        model.addAttribute("roles", RoleClaims.roleNames(auth.getAuthorities()));
        model.addAttribute("apiBase", ServletUriComponentsBuilder.fromCurrentContextPath().toUriString());

        String jeton = null;
        if (auth instanceof OAuth2AuthenticationToken oauth) {
            if (oauth.getPrincipal() instanceof OidcUser oidc) {
                model.addAttribute("email", oidc.getEmail());
                model.addAttribute("fullName", oidc.getFullName());
            }
            jeton = jetonKeycloak(oauth, request, response);
        } else {
            String email = users.findByUsernameIgnoreCase(auth.getName()).map(AppUser::getEmail).orElse(null);
            model.addAttribute("email", email);
            jeton = tokens.emettre(auth.getName(), email, auth.getAuthorities()).getTokenValue();
            model.addAttribute("tokenMinutes", tokens.dureeEnSecondes() / 60);
        }
        if (jeton != null) {
            model.addAttribute("token", decoder(jeton));
        }
        return "profil";
    }

    private String jetonKeycloak(OAuth2AuthenticationToken auth, HttpServletRequest request,
                                 HttpServletResponse response) {
        try {
            OAuth2AuthorizedClient client = clients.authorize(OAuth2AuthorizeRequest
                    .withClientRegistrationId(auth.getAuthorizedClientRegistrationId())
                    .principal(auth)
                    .attribute(HttpServletRequest.class.getName(), request)
                    .attribute(HttpServletResponse.class.getName(), response)
                    .build());
            return client == null ? null : client.getAccessToken().getTokenValue();
        } catch (OAuth2AuthorizationException | IllegalArgumentException e) {
            log.info("Jeton Keycloak indisponible pour {} : {}", auth.getName(), e.getMessage());
            return null;
        }
    }

    private JwtView decoder(String jeton) {
        String[] parties = jeton.split("\\.");
        if (parties.length < 3) {
            return new JwtView(jeton, jeton, "", "", "", "", null, null);
        }
        try {
            JsonNode header = json.readTree(Base64.getUrlDecoder().decode(parties[0]));
            JsonNode payload = json.readTree(new String(Base64.getUrlDecoder().decode(parties[1]),
                    StandardCharsets.UTF_8));
            LocalDateTime expiration = payload.hasNonNull("exp")
                    ? LocalDateTime.ofInstant(Instant.ofEpochSecond(payload.get("exp").asLong()), ZoneId.systemDefault())
                    : null;
            var joli = json.writerWithDefaultPrettyPrinter();
            return new JwtView(jeton, parties[0], parties[1], parties[2],
                    joli.writeValueAsString(header), joli.writeValueAsString(payload),
                    payload.path("iss").asText(null), expiration);
        } catch (Exception e) {
            return new JwtView(jeton, parties[0], parties[1], parties[2], "", "", null, null);
        }
    }
}
