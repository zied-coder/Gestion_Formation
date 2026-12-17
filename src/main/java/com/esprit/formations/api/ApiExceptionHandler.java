package com.esprit.formations.api;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Erreurs de l'API au format "Problem Details" (RFC 7807), messages traduits selon Accept-Language.
 * <pre>
 * { "type":"about:blank", "title":"Bad Request", "status":400, "detail":"...", "instance":"/api/themes",
 *   "errors": { "theme": "Ce champ est obligatoire." } }
 * </pre>
 * Les erreurs 401 / 403 liees au jeton sont produites par {@code ApiSecurityErrorHandler}.
 */
@RestControllerAdvice(basePackages = "com.esprit.formations.api")
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private final MessageSource messages;

    public ApiExceptionHandler(MessageSource messages) {
        this.messages = messages;
    }

    @ExceptionHandler(ApiException.class)
    public ProblemDetail metier(ApiException e, WebRequest request) {
        return probleme(e.getStatus(), texte(e.getMessageKey()), request);
    }

    @ExceptionHandler(ApiValidationException.class)
    public ProblemDetail validation(ApiValidationException e, WebRequest request) {
        return validation(e.getErrors(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail doublon(DataIntegrityViolationException e, WebRequest request) {
        return probleme(HttpStatus.CONFLICT, texte("error.duplicate"), request);
    }

    /** Mauvais identifiants sur POST /api/auth/login (meme message que le compte existe ou non). */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail identifiants(AuthenticationException e, WebRequest request) {
        return probleme(HttpStatus.UNAUTHORIZED, texte("auth.error"), request);
    }

    /** Erreurs des annotations @NotBlank, @Size... sur le corps JSON (@Valid @RequestBody). */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        return ResponseEntity.badRequest().body(validation(ex.getBindingResult(), request));
    }

    private ProblemDetail validation(Errors errors, WebRequest request) {
        ProblemDetail pd = probleme(HttpStatus.BAD_REQUEST, texte("api.error.validation"), request);
        Map<String, String> champs = new LinkedHashMap<>();
        for (FieldError fe : errors.getFieldErrors()) {
            champs.putIfAbsent(fe.getField(), messages.getMessage(fe, LocaleContextHolder.getLocale()));
        }
        errors.getGlobalErrors().forEach(ge ->
                champs.putIfAbsent("_global", messages.getMessage(ge, LocaleContextHolder.getLocale())));
        pd.setProperty("errors", champs);
        return pd;
    }

    private ProblemDetail probleme(HttpStatus status, String detail, WebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        if (request instanceof ServletWebRequest swr) {
            pd.setInstance(java.net.URI.create(swr.getRequest().getRequestURI()));
        }
        return pd;
    }

    private String texte(String cle) {
        return messages.getMessage(cle, null, cle, LocaleContextHolder.getLocale());
    }
}
