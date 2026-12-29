package com.tbpvital.savedmeal.dto;

import com.tbpvital.meal.MealType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SavedMealResponse(
        Long id,
        String name,
        MealType mealType,
        LocalDateTime createdAt,
        List<SavedMealItemResponse> items,
        BigDecimal totalCalories,
        BigDecimal totalProtein,
        BigDecimal totalCarbohydrates,
        BigDecimal totalFat
) {
}
