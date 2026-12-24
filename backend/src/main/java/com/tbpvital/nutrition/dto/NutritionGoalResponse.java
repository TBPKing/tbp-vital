package com.tbpvital.nutrition.dto;

import com.tbpvital.nutrition.GoalSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record NutritionGoalResponse(
        Long id,
        BigDecimal targetCalories,
        BigDecimal targetProtein,
        BigDecimal targetCarbohydrates,
        BigDecimal targetFat,
        GoalSource source,
        LocalDateTime updatedAt
) {
}
