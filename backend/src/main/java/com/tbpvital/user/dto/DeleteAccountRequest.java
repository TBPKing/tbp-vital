package com.tbpvital.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeleteAccountRequest(
        @NotBlank(message = "Parola este obligatorie")
        @Size(max = 72, message = "Parola nu poate depasi 72 de caractere")
        String password
) {
}
