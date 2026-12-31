package com.tbpvital.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @jakarta.validation.constraints.NotBlank(message = "Emailul este obligatoriu")
        @Email(message = "Adresa de email nu este valida")
        @Size(max = 254)
        String email,

        @jakarta.validation.constraints.NotBlank(message = "Parola este obligatorie")
        @Size(min = 8, max = 72,
                message = "Parola trebuie sa aiba intre 8 si 72 de caractere")
        String password,

        @jakarta.validation.constraints.NotBlank(message = "Numele de utilizator este obligatoriu")
        @Size(max = 50, message = "Numele nu poate depasi 50 de caractere")
        String displayName
) {
}
