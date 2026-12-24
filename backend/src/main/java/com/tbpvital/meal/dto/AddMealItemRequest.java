package com.tbpvital.meal.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AddMealItemRequest(

        @NotNull
        Long foodId,

        @NotNull
        @DecimalMin("0.01")
        @DecimalMax("10000.00")
        BigDecimal quantityGrams

) {
}
