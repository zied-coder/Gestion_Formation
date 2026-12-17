package com.esprit.formations.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ThemeRequest(
        @Schema(example = "Developpement Web avec Spring")
        @NotBlank(message = "{validation.required}")
        @Size(min = 3, max = 100, message = "{validation.theme}")
        String theme,

        @Schema(example = "spring, java, web")
        @Size(max = 255, message = "{validation.max}")
        String motsCles) {
}
