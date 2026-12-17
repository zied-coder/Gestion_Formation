package com.esprit.formations.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Erreurs de securite de l'API au format JSON "Problem Details" (RFC 7807) au lieu d'une redirection
 * vers la page de connexion :
 * <ul>
 *   <li>401 : jeton absent, invalide, expire ou d'un emetteur inconnu (+ en-tete WWW-Authenticate: Bearer ...) ;</li>
 *   <li>403 : jeton valide mais role insuffisant (ex. USER qui tente une modification reservee a ADMIN).</li>
 * </ul>
 */
@Component
public class ApiSecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final BearerTokenAuthenticationEntryPoint bearerEntryPoint = new BearerTokenAuthenticationEntryPoint();
    private final BearerTokenAccessDeniedHandler bearerDenied = new BearerTokenAccessDeniedHandler();
    private final ObjectMapper json;
    private final MessageSource messages;
    private final LocaleResolver locales;

    public ApiSecurityErrorHandler(ObjectMapper json, MessageSource messages, LocaleResolver locales) {
        this.json = json;
        this.messages = messages;
        this.locales = locales;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
            throws IOException {
        bearerEntryPoint.commence(request, response, e); // statut 401 + en-tete WWW-Authenticate
        // Raison technique (signature, expiration, emetteur...) seulement quand un jeton a ete presente
        String raison = e instanceof OAuth2AuthenticationException ? e.getMessage() : null;
        ecrire(request, response, HttpStatus.UNAUTHORIZED, "api.error.unauthorized", raison);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException {
        bearerDenied.handle(request, response, e); // statut 403 + en-tete WWW-Authenticate
        ecrire(request, response, HttpStatus.FORBIDDEN, "api.error.forbidden", null);
    }

    private void ecrire(HttpServletRequest request, HttpServletResponse response, HttpStatus statut,
                        String cle, String detailTechnique) throws IOException {
        var locale = locales.resolveLocale(request);
        Map<String, Object> corps = new LinkedHashMap<>();
        corps.put("type", "about:blank");
        corps.put("title", statut.getReasonPhrase());
        corps.put("status", statut.value());
        corps.put("detail", messages.getMessage(cle, null, statut.getReasonPhrase(), locale));
        corps.put("instance", request.getRequestURI());
        if (detailTechnique != null) {
            corps.put("error_description", detailTechnique);
        }
        response.setStatus(statut.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getOutputStream(), corps);
    }
}
