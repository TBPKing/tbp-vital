package com.tbpvital.meal.dto;

import com.tbpvital.meal.MealType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateMealRequest(

        @NotNull
        MealType mealType,

        @NotNull
        LocalDate mealDate,

        @Size(max = 500)
        String note

) {
}
