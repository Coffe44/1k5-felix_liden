package org.example._k5felix_liden.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AiResponseDto(
        @NotBlank
        @Size(max = 280)
        String summary,

        @NotNull
        @Pattern(regexp = "GENERAL|TECHNICAL|SECURITY|BUSINESS|OTHER")
        String category,

        @NotNull
        @Pattern(regexp = "POSITIVE|NEUTRAL|NEGATIVE")
        String sentiment,

        @NotNull
        @DecimalMin("0.0")
        @DecimalMax("1.0")
        Double confidence,

        @NotNull
        @Min(0)
        @Max(100)
        Integer riskScore,

        @NotNull
        Boolean actionRequired
) {
}
