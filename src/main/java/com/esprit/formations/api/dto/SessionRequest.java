package com.esprit.formations.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record SessionRequest(
        @Schema(example = "Developpement d'applications Web avec Spring Boot")
        @NotBlank(message = "{validation.required}")
        @Size(min = 5, max = 255, message = "{validation.description}")
        String description,

        @Schema(example = "2026-11-02")
        @NotNull(message = "{validation.required}")
        LocalDate dateDebut,

        @Schema(example = "2026-11-13")
        @NotNull(message = "{validation.required}")
        LocalDate dateFin,

        @Schema(example = "1")
        @NotNull(message = "{validation.required}")
        Long themeId,

        @Schema(description = "Optionnel", example = "1")
        Long formateurId) {
}
