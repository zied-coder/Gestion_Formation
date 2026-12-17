package com.esprit.formations.config;

import com.esprit.formations.security.KeycloakProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;

/** S'applique uniquement aux pages web (Thymeleaf), pas a l'API REST. */
@ControllerAdvice(basePackages = "com.esprit.formations.controller")
public class WebAdvice {

    private final KeycloakProperties keycloak;

    public WebAdvice(KeycloakProperties keycloak) {
        this.keycloak = keycloak;
    }

    /** Chemin courant : sert a mettre en surbrillance le menu actif. */
    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    /** Affiche ou non le bouton "Se connecter avec Keycloak". */
    @ModelAttribute("keycloakEnabled")
    public boolean keycloakEnabled() {
        return keycloak.enabled();
    }

    /** Origine de la connexion : "keycloak" (SSO OpenID Connect) ou "local" (formulaire / remember-me). */
    @ModelAttribute("authSource")
    public String authSource(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        return authentication instanceof OAuth2AuthenticationToken ? "keycloak" : "local";
    }

    /** Supprime les espaces autour des textes saisis ; une saisie vide devient null. */
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }
}
