package com.esprit.formations.config;

import com.esprit.formations.service.CustomUserDetailsService;
import com.esprit.formations.service.LoginAttemptService;
import com.esprit.formations.service.TurnstileService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, CustomUserDetailsService userDetailsService,
                                           TurnstileService turnstile, LoginAttemptService attempts) throws Exception {
        http
            .userDetailsService(userDetailsService)
            .addFilterBefore(new LoginProtectionFilter(turnstile, attempts), UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                // Pages publiques : connexion, inscription, changement de langue, ressources statiques
                .requestMatchers("/login", "/register", "/forgot-password", "/reset-password", "/error", "/error/**",
                        "/css/**", "/js/**", "/img/**", "/lang/**").permitAll()
                // Consultation : USER et ADMIN
                .requestMatchers(HttpMethod.GET, "/", "/recherche", "/sessions", "/sessions/voir/**")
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
                .key("formations-remember-me-key")
                .rememberMeParameter("remember-me")
                .tokenValiditySeconds(14 * 24 * 60 * 60)
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .deleteCookies("JSESSIONID", "remember-me")
                .permitAll()
            );
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
