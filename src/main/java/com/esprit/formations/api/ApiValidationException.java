package com.esprit.formations.api;

import org.springframework.validation.Errors;

/** Regles metier non respectees (ex. date de fin avant la date de debut) : reponse 400. */
public class ApiValidationException extends RuntimeException {

    private final transient Errors errors;

    public ApiValidationException(Errors errors) {
        super("Validation failed");
        this.errors = errors;
    }

    public Errors getErrors() {
        return errors;
    }
}
