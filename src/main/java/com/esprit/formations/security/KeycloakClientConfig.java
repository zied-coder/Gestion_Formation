package com.esprit.formations.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Connexion SSO de l'interface web avec Keycloak (OpenID Connect, flux "Authorization Code" + PKCE).
 * <pre>
 * Navigateur -> /oauth2/authorization/keycloak -> page de connexion Keycloak
 *            -> /login/oauth2/code/keycloak?code=... -> l'application echange le code contre les jetons
 *               (ID token + access token JWT + refresh token) et ouvre une session.
 * </pre>
 * Les points d'acces sont declares explicitement (pas de decouverte au demarrage) : l'application demarre
 * meme si Keycloak n'est pas lance ; seul le bouton "Se connecter avec Keycloak" sera alors indisponible.
 */
@Configuration
public class KeycloakClientConfig {

    public static final String REGISTRATION_ID = "keycloak";

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(KeycloakProperties kc) {
        ClientRegistration keycloak = ClientRegistration.withRegistrationId(REGISTRATION_ID)
                .clientName("Keycloak")
                .clientId(kc.clientId())
                .clientSecret(kc.clientSecret())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "profile", "email")
                .issuerUri(kc.issuerUri())
                .authorizationUri(kc.publicEndpoint("auth"))
                .tokenUri(kc.internalEndpoint("token"))
                .jwkSetUri(kc.internalEndpoint("certs"))
                .userInfoUri(kc.internalEndpoint("userinfo"))
                .userNameAttributeName("preferred_username")
                .providerConfigurationMetadata(Map.of("end_session_endpoint", kc.publicEndpoint("logout")))
                .build();
        return new InMemoryClientRegistrationRepository(keycloak);
    }

    /** Les jetons Keycloak de l'utilisateur sont conserves dans sa session HTTP. */
    @Bean
    public OAuth2AuthorizedClientRepository authorizedClientRepository() {
        return new HttpSessionOAuth2AuthorizedClientRepository();
    }

    /** Fournit un access token valide, en le renouvelant avec le refresh token s'il a expire. */
    @Bean
    public OAuth2AuthorizedClientManager authorizedClientManager(ClientRegistrationRepository registrations,
                                                                 OAuth2AuthorizedClientRepository clients) {
        DefaultOAuth2AuthorizedClientManager manager = new DefaultOAuth2AuthorizedClientManager(registrations, clients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .authorizationCode()
                .refreshToken()
                .build());
        return manager;
    }

    /** Ajoute PKCE (code_challenge S256) a la redirection vers Keycloak, recommande par OAuth 2.1. */
    public static OAuth2AuthorizationRequestResolver pkceResolver(ClientRegistrationRepository registrations) {
        DefaultOAuth2AuthorizationRequestResolver resolver =
                new DefaultOAuth2AuthorizationRequestResolver(registrations, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
        return resolver;
    }

    /**
     * Deconnexion : un utilisateur Keycloak est aussi deconnecte de Keycloak (RP-Initiated Logout, SSO global),
     * un utilisateur local est simplement renvoye vers la page de connexion.
     */
    public static LogoutSuccessHandler logoutSuccessHandler(ClientRegistrationRepository registrations) {
        OidcClientInitiatedLogoutSuccessHandler handler = new OidcClientInitiatedLogoutSuccessHandler(registrations);
        handler.setPostLogoutRedirectUri("{baseUrl}/login?logout");
        handler.setDefaultTargetUrl("/login?logout");
        return handler;
    }

    /** Roles Keycloak (claim "roles" / "realm_access.roles" de l'ID token) vers ROLE_ADMIN / ROLE_USER. */
    public static GrantedAuthoritiesMapper keycloakAuthoritiesMapper() {
        return autorites -> {
            Set<GrantedAuthority> resultat = new LinkedHashSet<>();
            for (GrantedAuthority a : autorites) {
                if (a instanceof OidcUserAuthority oidc) {
                    resultat.addAll(RoleClaims.toAuthorities(oidc.getIdToken().getClaims()));
                    if (oidc.getUserInfo() != null) {
                        resultat.addAll(RoleClaims.toAuthorities(oidc.getUserInfo().getClaims()));
                    }
                } else if (a instanceof OAuth2UserAuthority oauth2) {
                    resultat.addAll(RoleClaims.toAuthorities(oauth2.getAttributes()));
                }
            }
            return resultat;
        };
    }
}
