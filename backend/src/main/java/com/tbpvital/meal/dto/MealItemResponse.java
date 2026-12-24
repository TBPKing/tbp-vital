package com.tbpvital.meal.dto;

import java.math.BigDecimal;

public record MealItemResponse(
        Long id,
        Long foodId,
        String foodName,
        BigDecimal quantityGrams,
        BigDecimal calories,
        BigDecimal protein,
        BigDecimal carbohydrates,
        BigDecimal fat
) {
}
