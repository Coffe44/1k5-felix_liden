package org.example._k5felix_liden.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiAnalyzeRequestDto(
        @NotBlank
        @Size(max = 4000)
        String text
) {
}
