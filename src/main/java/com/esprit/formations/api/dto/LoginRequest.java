package com.esprit.formations.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(description = "Nom d'utilisateur ou email", example = "admin")
        @NotBlank(message = "{validation.required}")
        String username,

        @Schema(example = "admin123")
        @NotBlank(message = "{validation.required}")
        String password) {
}
