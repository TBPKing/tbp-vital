
package com.tbpvital.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Emailul este obligatoriu")
        @Email(message = "Adresa de email nu este valida")
        @Size(max = 254)
        String email,

        @NotBlank(message = "Parola este obligatorie")
        @Size(min = 8, max = 72,
                message = "Parola trebuie sa aiba intre 8 si 72 de caractere")
        String password

) {
}
