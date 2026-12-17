package com.esprit.formations.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.time.Instant;
import java.util.List;

/** Reponse de connexion, au format des reponses de jeton OAuth 2.0 (RFC 6749 section 5.1). */
@JsonPropertyOrder({"access_token", "token_type", "expires_in", "expires_at", "roles"})
public record TokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("expires_in") long expiresIn,
        @JsonProperty("expires_at") Instant expiresAt,
        List<String> roles) {
}
