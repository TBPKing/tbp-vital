package com.tbpvital.meal.dto;

import com.tbpvital.meal.MealType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record MealResponse(
        Long id,
        MealType mealType,
        LocalDate mealDate,
        String note,
        LocalDateTime createdAt,
        List<MealItemResponse> items,
        BigDecimal totalCalories,
        BigDecimal totalProtein,
        BigDecimal totalCarbohydrates,
        BigDecimal totalFat
) {
}
