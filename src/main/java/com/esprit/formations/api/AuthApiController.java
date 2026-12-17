package com.esprit.formations.api;

import com.esprit.formations.api.dto.LoginRequest;
import com.esprit.formations.api.dto.MeDto;
import com.esprit.formations.api.dto.TokenResponse;
import com.esprit.formations.model.AppUser;
import com.esprit.formations.repository.AppUserRepository;
import com.esprit.formations.security.JwtKeys;
import com.esprit.formations.security.JwtProperties;
import com.esprit.formations.security.JwtTokenService;
import com.esprit.formations.security.RoleClaims;
import com.esprit.formations.service.LoginAttemptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "1. Authentification", description = "Obtenir un JWT de l'application et inspecter le jeton courant")
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final LoginAttemptService attempts;
    private final JwtTokenService tokens;
    private final JwtKeys keys;
    private final JwtProperties jwtProperties;
    private final AppUserRepository users;

    public AuthApiController(AuthenticationManager authenticationManager, LoginAttemptService attempts,
                             JwtTokenService tokens, JwtKeys keys, JwtProperties jwtProperties,
                             AppUserRepository users) {
        this.authenticationManager = authenticationManager;
        this.attempts = attempts;
        this.tokens = tokens;
        this.keys = keys;
        this.jwtProperties = jwtProperties;
        this.users = users;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Connexion d'un compte local : renvoie un JWT signe (RS256)",
            description = "Le jeton s'utilise ensuite dans l'en-tete : Authorization: Bearer <access_token>. "
                    + "5 echecs consecutifs verrouillent le compte (reponse 429).")
    public TokenResponse login(@Valid @RequestBody LoginRequest demande) {
        if (attempts.isLocked(demande.username())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "auth.locked");
        }
        Authentication auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(demande.username(), demande.password()));

        String email = users.findByUsernameIgnoreCase(auth.getName()).map(AppUser::getEmail).orElse(null);
        Jwt jwt = tokens.emettre(auth.getName(), email, auth.getAuthorities());
        return new TokenResponse(jwt.getTokenValue(), "Bearer", tokens.dureeEnSecondes(), jwt.getExpiresAt(),
                RoleClaims.roleNames(auth.getAuthorities()));
    }

    @GetMapping("/me")
    @Operation(summary = "Identite et roles lus dans le jeton presente (jeton de l'application ou de Keycloak)")
    public MeDto me(@AuthenticationPrincipal Jwt jwt, Authentication auth) {
        String emetteur = jwt.getIssuer() == null ? null : jwt.getIssuer().toString();
        String source = jwtProperties.issuer().equals(emetteur) ? "application" : "keycloak";
        return new MeDto(auth.getName(), jwt.getClaimAsString("email"), RoleClaims.roleNames(auth.getAuthorities()),
                source, emetteur, jwt.getIssuedAt(), jwt.getExpiresAt());
    }

    @GetMapping("/jwks")
    @SecurityRequirements
    @Operation(summary = "Cle publique (format JWKS) permettant a tout service de verifier les JWT de l'application")
    public Map<String, Object> jwks() {
        return keys.publicJwkSet();
    }
}
