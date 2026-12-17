package com.esprit.formations.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * Identite extraite du jeton presente a l'API.
 *
 * @param source "application" (jeton de POST /api/auth/login) ou "keycloak"
 */
public record MeDto(String username, String email, List<String> roles, String source, String issuer,
                    Instant issuedAt, Instant expiresAt) {
}
