package com.esprit.formations.api;

import org.springframework.http.HttpStatus;

/** Erreur metier de l'API : statut HTTP + cle de message traduite (messages*.properties). */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String messageKey;

    public ApiException(HttpStatus status, String messageKey) {
        super(messageKey);
        this.status = status;
        this.messageKey = messageKey;
    }

    public static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "msg.notfound");
    }

    public static ApiException conflict(String messageKey) {
        return new ApiException(HttpStatus.CONFLICT, messageKey);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
