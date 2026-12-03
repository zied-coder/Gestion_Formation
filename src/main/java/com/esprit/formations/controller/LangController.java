package com.esprit.formations.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.LocaleResolver;

import java.net.URI;
import java.util.List;
import java.util.Locale;

@Controller
public class LangController {

    private static final List<String> SUPPORTEES = List.of("fr", "en", "ar", "es");

    private final LocaleResolver localeResolver;

    public LangController(LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    @GetMapping("/lang/{code}")
    public String changer(@PathVariable String code, HttpServletRequest request, HttpServletResponse response) {
        if (SUPPORTEES.contains(code)) {
            localeResolver.setLocale(request, response, Locale.forLanguageTag(code));
        }
        return "redirect:" + retour(request);
    }

    /** Retourne a la page precedente (meme site uniquement, jamais vers une page de traitement POST). */
    private String retour(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null) {
            return "/";
        }
        try {
            URI uri = URI.create(referer);
            boolean memeHote = request.getServerName().equalsIgnoreCase(uri.getHost());
            String chemin = uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
            if (!memeHote || chemin.contains("/enregistrer") || chemin.contains("/supprimer")) {
                return "/";
            }
            return uri.getRawQuery() == null ? chemin : chemin + "?" + uri.getRawQuery();
        } catch (IllegalArgumentException e) {
            return "/";
        }
    }
}
