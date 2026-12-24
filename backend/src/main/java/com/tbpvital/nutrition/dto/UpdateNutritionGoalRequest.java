package com.tbpvital.nutrition.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateNutritionGoalRequest(

        @NotNull
        @DecimalMin("500.00")
        @DecimalMax("10000.00")
        BigDecimal targetCalories,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("1000.00")
        BigDecimal targetProtein,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("1500.00")
        BigDecimal targetCarbohydrates,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("500.00")
        BigDecimal targetFat
) {
}
