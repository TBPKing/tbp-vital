package com.tbpvital.savedmeal.dto;

import java.math.BigDecimal;

public record SavedMealItemResponse(
        Long foodId,
        String foodName,
        BigDecimal quantityGrams,
        BigDecimal calories,
        BigDecimal protein,
        BigDecimal carbohydrates,
        BigDecimal fat
) {
}
