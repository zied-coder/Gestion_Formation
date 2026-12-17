package com.esprit.formations.api;

import com.esprit.formations.security.JwtKeys;
import com.esprit.formations.security.JwtProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Securite de l'API REST : jetons JWT de l'application (emis par POST /api/auth/login) et controle des roles.
 * Les jetons Keycloak suivent le meme chemin de validation (seul l'emetteur et la cle publique different).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiJwtSecurityTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JwtKeys keys;
    @Autowired
    JwtProperties jwtProperties;

    // ------------------------------------------------------------ outils

    private String login(String username, String password) throws Exception {
        String reponse = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new com.esprit.formations.api.dto.LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(reponse).get("access_token").asText();
    }

    private static String bearer(String jeton) {
        return "Bearer " + jeton;
    }

    /** Jeton signe avec la VRAIE cle de l'application, mais avec les claims choisis par le test. */
    private String jetonSigne(String emetteur, String audience, Instant expiration) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(emetteur).audience(List.of(audience)).subject("admin")
                .issuedAt(expiration.minus(2, ChronoUnit.HOURS)).expiresAt(expiration)
                .claim("preferred_username", "admin").claim("roles", List.of("ADMIN"))
                .build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(keys.rsaKey())))
                .encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
                .getTokenValue();
    }

    // ------------------------------------------------------------ authentification

    @Test
    void sansJetonLApiRepond401EnJson() throws Exception {
        mvc.perform(get("/api/themes"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginRenvoieUnJwtRs256Utilisable() throws Exception {
        String jeton = login("admin", "admin123");

        String[] parties = jeton.split("\\.");
        assertThat(parties).hasSize(3);
        String header = new String(Base64.getUrlDecoder().decode(parties[0]), StandardCharsets.UTF_8);
        assertThat(header).contains("\"alg\":\"RS256\"");

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"))
                .andExpect(jsonPath("$.source").value("application"))
                .andExpect(jsonPath("$.issuer").value(jwtProperties.issuer()));
    }

    @Test
    void loginAccepteAussiLEmail() throws Exception {
        String jeton = login("user@formations.tn", "user123");
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(jsonPath("$.username").value("user"));
    }

    @Test
    void mauvaisMotDePasse401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"faux\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Identifiants incorrects."));
    }

    @Test
    void compteVerrouilleApresCinqEchecs() throws Exception {
        String corps = "{\"username\":\"intrus\",\"password\":\"essai\"}";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void jwksPublieLaCleQuePubliqueJamaisLaClePrivee() throws Exception {
        mvc.perform(get("/api/auth/jwks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].kid").value(keys.keyId()))
                .andExpect(jsonPath("$.keys[0].n").exists())
                .andExpect(jsonPath("$.keys[0].d").doesNotExist())
                .andExpect(jsonPath("$.keys[0].p").doesNotExist());
    }

    // ------------------------------------------------------------ jetons refuses

    @Test
    void jetonModifieRefuse() throws Exception {
        // Un USER tente de se donner le role ADMIN en modifiant le payload : la signature ne correspond plus.
        String[] parties = login("user", "user123").split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parties[1]), StandardCharsets.UTF_8)
                .replace("\"USER\"", "\"ADMIN\"");
        String falsifie = parties[0] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8))
                + "." + parties[2];

        mvc.perform(get("/api/apprenants").header(HttpHeaders.AUTHORIZATION, bearer(falsifie)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")));
    }

    @Test
    void jetonExpireRefuse() throws Exception {
        String expire = jetonSigne(jwtProperties.issuer(), jwtProperties.audience(), Instant.now().minus(1, ChronoUnit.HOURS));
        mvc.perform(get("/api/themes").header(HttpHeaders.AUTHORIZATION, bearer(expire)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("expired")));
    }

    @Test
    void emetteurInconnuRefuse() throws Exception {
        String jeton = jetonSigne("https://pirate.example.com", jwtProperties.audience(), Instant.now().plusSeconds(600));
        mvc.perform(get("/api/themes").header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void audienceIncorrecteRefusee() throws Exception {
        String jeton = jetonSigne(jwtProperties.issuer(), "autre-api", Instant.now().plusSeconds(600));
        mvc.perform(get("/api/themes").header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jetonMalForme401() throws Exception {
        mvc.perform(get("/api/themes").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------ autorisations par role

    @Test
    void userPeutLireMaisPasModifier() throws Exception {
        String jeton = login("user", "user123");
        mvc.perform(get("/api/themes").header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/stats").header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apprenants").value(3));
        mvc.perform(post("/api/themes").header(HttpHeaders.AUTHORIZATION, bearer(jeton))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"theme\":\"Securite des API\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/apprenants").header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPeutCreerModifierSupprimer() throws Exception {
        String jeton = login("admin", "admin123");
        String reponse = mvc.perform(post("/api/themes").header(HttpHeaders.AUTHORIZATION, bearer(jeton))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"theme\":\"Keycloak et JWT\",\"motsCles\":\"oauth2, oidc\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/themes/")))
                .andExpect(jsonPath("$.theme").value("Keycloak et JWT"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(reponse).get("id").asLong();

        mvc.perform(put("/api/themes/" + id).header(HttpHeaders.AUTHORIZATION, bearer(jeton))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"theme\":\"Keycloak, OAuth2 et JWT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theme").value("Keycloak, OAuth2 et JWT"));

        mvc.perform(delete("/api/themes/" + id).header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/themes/" + id).header(HttpHeaders.AUTHORIZATION, bearer(jeton)))
                .andExpect(status().isNotFound());
    }

    @Test
    void lesRolesKeycloakSontAussiAppliques() throws Exception {
        // Simule un jeton deja valide (ex. emis par Keycloak) portant le role USER
        mvc.perform(delete("/api/themes/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/formateurs").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Ben Salah"));
    }

    // ------------------------------------------------------------ validation (400) traduite

    @Test
    void validationRenvoie400AvecMessagesTraduits() throws Exception {
        mvc.perform(post("/api/themes").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.theme").value("This field is required."));
    }

    @Test
    void lesReglesMetierDesSessionsSontAppliquees() throws Exception {
        var admin = jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
        String theme = mvc.perform(post("/api/themes").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"theme\":\"Developpement Web avec Spring\"}"))
                .andReturn().getResponse().getContentAsString();
        long themeId = json.readTree(theme).get("id").asLong();

        mvc.perform(post("/api/sessions").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Session invalide\",\"dateDebut\":\"2026-11-13\","
                                + "\"dateFin\":\"2026-11-02\",\"themeId\":" + themeId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dateFin").value(
                        "La date de fin doit être postérieure ou égale à la date de début."));

        mvc.perform(post("/api/sessions").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Developpement d'applications Web avec Spring Boot\","
                                + "\"dateDebut\":\"2026-11-02\",\"dateFin\":\"2026-11-13\",\"themeId\":" + themeId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.theme.libelle").value("Developpement Web avec Spring"));

        mvc.perform(get("/api/sessions").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .param("themeId", String.valueOf(themeId))
                        .param("du", "2026-11-01").param("au", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
