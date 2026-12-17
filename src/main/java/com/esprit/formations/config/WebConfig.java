package com.esprit.formations.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

/**
 * Internationalisation (francais par defaut) :
 * <ul>
 *   <li>interface web : la langue choisie est memorisee dans un cookie ;</li>
 *   <li>API REST (/api/**) : la langue suit l'en-tete HTTP "Accept-Language" (fr, en, ar, es).</li>
 * </ul>
 */
@Configuration
public class WebConfig {

    @Bean
    public LocaleResolver localeResolver() {
        CookieLocaleResolver cookie = new CookieLocaleResolver("APP_LANG");
        cookie.setDefaultLocale(Locale.FRENCH);
        cookie.setCookieMaxAge(Duration.ofDays(365));
        cookie.setCookiePath("/");

        AcceptHeaderLocaleResolver entete = new AcceptHeaderLocaleResolver();
        entete.setSupportedLocales(List.of(Locale.FRENCH, Locale.ENGLISH, Locale.forLanguageTag("ar"), Locale.forLanguageTag("es")));
        entete.setDefaultLocale(Locale.FRENCH);

        return new LocaleResolver() {
            @Override
            public Locale resolveLocale(HttpServletRequest request) {
                return estApi(request) ? entete.resolveLocale(request) : cookie.resolveLocale(request);
            }

            @Override
            public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
                cookie.setLocale(request, response, locale);
            }
        };
    }

    private static boolean estApi(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }
}
