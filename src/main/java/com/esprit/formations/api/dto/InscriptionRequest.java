package com.esprit.formations.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;

public record InscriptionRequest(
        @Schema(example = "1")
        @NotNull(message = "{validation.required}")
        Long apprenantId,

        @Schema(example = "1")
        @NotNull(message = "{validation.required}")
        Long sessionId,

        @Schema(description = "Optionnel : aujourd'hui par defaut")
        @PastOrPresent(message = "{validation.pastOrPresent}")
        LocalDate dateInscription) {
}
