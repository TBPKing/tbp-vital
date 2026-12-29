package com.tbpvital.savedmeal.dto;

import com.tbpvital.meal.MealType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateSavedMealRequest(

        @NotBlank
        @Size(max = 100)
        String name,

        @NotNull
        MealType mealType,

        @NotEmpty
        @Size(max = 50)
        List<@Valid SavedMealItemRequest> items

) {
}
