package com.tbpvital.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateDisplayNameRequest(
        @NotBlank(message = "Numele este obligatoriu")
        @Size(max = 50, message = "Numele nu poate depasi 50 de caractere")
        String displayName
) {
}
