package com.esprit.formations.config;

import com.esprit.formations.security.ApiSecurityErrorHandler;
import com.esprit.formations.security.KeycloakClientConfig;
import com.esprit.formations.security.KeycloakProperties;
import com.esprit.formations.service.CustomUserDetailsService;
import com.esprit.formations.service.LoginAttemptService;
import com.esprit.formations.service.TurnstileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Deux chaines de securite independantes :
 * <ol>
 *   <li><b>API REST /api/**</b> : sans etat (stateless), sans cookie ni CSRF, authentification par jeton
 *       "Authorization: Bearer &lt;JWT&gt;" (JWT de l'application OU de Keycloak). Les roles sont verifies
 *       sur chaque methode avec {@code @PreAuthorize}.</li>
 *   <li><b>Interface web (Thymeleaf)</b> : session + CSRF, connexion par formulaire (comptes locaux)
 *       ou par Keycloak (SSO OpenID Connect).</li>
 * </ol>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    // ------------------------------------------------------------------ API REST (JWT)
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http,
                                              JwtIssuerAuthenticationManagerResolver jwtResolver,
                                              ApiSecurityErrorHandler errors) throws Exception {
        http
            .securityMatcher("/api/**")
            .cors(cors -> { })
            .csrf(csrf -> csrf.disable()) // pas de cookie de session : le jeton Bearer n'est jamais envoye automatiquement
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/jwks").permitAll()
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(rs -> rs
                .authenticationManagerResolver(jwtResolver)
                .authenticationEntryPoint(errors)
                .accessDeniedHandler(errors)
            )
            .exceptionHandling(ex -> ex.authenticationEntryPoint(errors).accessDeniedHandler(errors));
        return http.build();
    }

    // ------------------------------------------------------------------ Interface web
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http, CustomUserDetailsService userDetailsService,
                                              TurnstileService turnstile, LoginAttemptService attempts,
                                              KeycloakProperties keycloak,
                                              ClientRegistrationRepository registrations,
                                              @Value("${app.security.remember-me-key}") String rememberMeKey)
            throws Exception {
        http
            // Comptes locaux (base + BCrypt). Ne pas imposer un AuthenticationManager ici : Spring doit pouvoir
            // y ajouter les fournisseurs OAuth2 / OpenID Connect qui traitent le retour de Keycloak.
            .userDetailsService(userDetailsService)
            .addFilterBefore(new LoginProtectionFilter(turnstile, attempts), UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                // Pages publiques : connexion, inscription, changement de langue, ressources statiques
                .requestMatchers("/login", "/register", "/forgot-password", "/reset-password", "/error", "/error/**",
                        "/css/**", "/js/**", "/img/**", "/lang/**").permitAll()
                // Documentation de l'API (l'API elle-meme reste protegee par jeton)
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // Consultation : USER et ADMIN
                .requestMatchers(HttpMethod.GET, "/", "/recherche", "/sessions", "/sessions/voir/**", "/profil")
                    .hasAnyRole("USER", "ADMIN")
                // Gestion : ADMIN uniquement
                .anyRequest().hasRole("ADMIN")
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error")
                .permitAll()
            )
            .rememberMe(rm -> rm
                .key(rememberMeKey)
                .userDetailsService(userDetailsService)
                .rememberMeParameter("remember-me")
                .tokenValiditySeconds(14 * 24 * 60 * 60)
            )
            .logout(logout -> logout
                .logoutSuccessHandler(KeycloakClientConfig.logoutSuccessHandler(registrations))
                .deleteCookies("JSESSIONID", "remember-me")
                .permitAll()
            );

        if (keycloak.enabled()) {
            http.oauth2Login(oauth -> oauth
                .loginPage("/login")
                .authorizationEndpoint(a -> a.authorizationRequestResolver(
                        KeycloakClientConfig.pkceResolver(registrations)))
                .userInfoEndpoint(u -> u.userAuthoritiesMapper(KeycloakClientConfig.keycloakAuthoritiesMapper()))
                .defaultSuccessUrl("/", true)
                .failureHandler((request, response, e) -> {
                    log.warn("Echec de la connexion Keycloak : {}", e.getMessage());
                    response.sendRedirect(request.getContextPath() + "/login?sso-error");
                })
            );
        }
        return http.build();
    }

    // ------------------------------------------------------------------ Beans communs

    /**
     * Authentification des comptes locaux (base de donnees + BCrypt) pour POST /api/auth/login.
     * Elle publie les memes evenements de succes / echec que le formulaire web : le verrouillage
     * anti-force brute (LoginAttemptService) s'applique donc aux deux.
     */
    @Bean
    public AuthenticationManager authenticationManager(CustomUserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder,
                                                       AuthenticationEventPublisher eventPublisher) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        ProviderManager manager = new ProviderManager(provider);
        manager.setAuthenticationEventPublisher(eventPublisher);
        return manager;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** CORS de l'API : autorise un front-end separe (Angular, React...) a appeler /api/** avec un jeton. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:4200}") List<String> origines) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origines);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept-Language"));
        cors.setExposedHeaders(List.of("Location", "WWW-Authenticate"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
