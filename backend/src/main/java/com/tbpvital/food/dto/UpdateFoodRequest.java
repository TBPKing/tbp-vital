package com.tbpvital.food.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateFoodRequest(

        @NotBlank(message = "Numele alimentului este obligatoriu")
        @Size(max = 150, message = "Numele poate avea maximum 150 de caractere")
        String name,

        @NotNull(message = "Caloriile sunt obligatorii")
        @DecimalMin(value = "0.0", message = "Caloriile nu pot fi negative")
        BigDecimal calories,

        @NotNull(message = "Proteinele sunt obligatorii")
        @DecimalMin(value = "0.0", message = "Proteinele nu pot fi negative")
        BigDecimal protein,

        @NotNull(message = "Carbohidratii sunt obligatorii")
        @DecimalMin(value = "0.0", message = "Carbohidratii nu pot fi negative")
        BigDecimal carbohydrates,

        @NotNull(message = "Grasimile sunt obligatorii")
        @DecimalMin(value = "0.0", message = "Grasimile nu pot fi negative")
        BigDecimal fat

) {
}
