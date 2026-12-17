package com.esprit.formations.web;

import com.esprit.formations.security.KeycloakClientConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Interface web : formulaire local, SSO Keycloak (OpenID Connect) et controle des roles. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ClientRegistrationRepository registrations;

    private ClientRegistration keycloak() {
        return registrations.findByRegistrationId(KeycloakClientConfig.REGISTRATION_ID);
    }

    @Test
    void visiteurAnonymeRedirigeVersLaConnexion() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void pageDeConnexionProposeKeycloak() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/oauth2/authorization/keycloak")));
    }

    @Test
    void boutonKeycloakRedirigeVersKeycloakAvecPkce() throws Exception {
        mvc.perform(get("/oauth2/authorization/keycloak"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", allOf(
                        startsWith("http://localhost:8180/realms/formations/protocol/openid-connect/auth?"),
                        containsString("client_id=formations-web"),
                        containsString("response_type=code"),
                        containsString("scope=openid%20profile%20email"),
                        containsString("code_challenge="),
                        containsString("code_challenge_method=S256"))));
    }

    /**
     * Non-regression : le retour de Keycloak (?code=...&state=...) doit etre pris en charge par le fournisseur
     * OpenID Connect, qui tente d'echanger le code contre des jetons (ici refuse : code invalide ou Keycloak arrete).
     */
    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void leRetourDeKeycloakEstTraiteParLeFournisseurOidc(CapturedOutput sortie) throws Exception {
        MockHttpSession session = new MockHttpSession();
        String location = mvc.perform(get("/oauth2/authorization/keycloak").session(session))
                .andReturn().getResponse().getHeader("Location");
        String state = UriComponentsBuilder.fromUriString(location).build().getQueryParams().getFirst("state");

        mvc.perform(get("/login/oauth2/code/keycloak").session(session)
                        .param("code", "code-invalide")
                        .param("state", URLDecoder.decode(state, StandardCharsets.UTF_8)))
                .andExpect(redirectedUrl("/login?sso-error"));
        assertThat(sortie).contains("Echec de la connexion Keycloak").doesNotContain("No AuthenticationProvider");
    }

    @Test
    void connexionLocaleParFormulaire() throws Exception {
        mvc.perform(formLogin("/login").user("admin").password("admin123"))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void userNePeutPasGererLesThemes() throws Exception {
        mvc.perform(get("/sessions")).andExpect(status().isOk());
        mvc.perform(get("/themes")).andExpect(status().isForbidden());
    }

    @Test
    void utilisateurKeycloakAdminAccedeALaGestion() throws Exception {
        mvc.perform(get("/themes").with(oidcLogin().clientRegistration(keycloak())
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void utilisateurKeycloakSansRoleAdminRefuse() throws Exception {
        mvc.perform(get("/apprenants").with(oidcLogin().clientRegistration(keycloak())
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void profilLocalAfficheUnJwtDeLApplication() throws Exception {
        mvc.perform(get("/profil").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("jwt-raw")))
                .andExpect(content().string(containsString("&quot;RS256&quot;")))
                .andExpect(content().string(containsString("Compte local")));
    }

    @Test
    void profilKeycloakAfficheLaSourceSso() throws Exception {
        mvc.perform(get("/profil").with(oidcLogin().clientRegistration(keycloak())
                        .idToken(t -> t.claim("preferred_username", "admin").claim("email", "admin@formations.tn"))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Keycloak SSO")));
    }

    @Test
    void deconnexionKeycloakTermineAussiLaSessionKeycloak() throws Exception {
        mvc.perform(post("/logout").with(csrf()).with(oidcLogin().clientRegistration(keycloak())))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", allOf(
                        startsWith("http://localhost:8180/realms/formations/protocol/openid-connect/logout?"),
                        containsString("id_token_hint="),
                        containsString("post_logout_redirect_uri="))));
    }

    @Test
    void deconnexionLocaleRevientSurLaConnexion() throws Exception {
        mvc.perform(post("/logout").with(csrf()).with(user("user").roles("USER")))
                .andExpect(redirectedUrl("/login?logout"));
    }
}
