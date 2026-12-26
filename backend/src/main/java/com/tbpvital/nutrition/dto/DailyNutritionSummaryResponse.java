package com.tbpvital.nutrition.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyNutritionSummaryResponse(
        LocalDate date,

        BigDecimal consumedCalories,
        BigDecimal targetCalories,
        BigDecimal remainingCalories,
        BigDecimal caloriesProgressPercent,

        BigDecimal consumedProtein,
        BigDecimal targetProtein,
        BigDecimal remainingProtein,
        BigDecimal proteinProgressPercent,

        BigDecimal consumedCarbohydrates,
        BigDecimal targetCarbohydrates,
        BigDecimal remainingCarbohydrates,
        BigDecimal carbohydratesProgressPercent,

        BigDecimal consumedFat,
        BigDecimal targetFat,
        BigDecimal remainingFat,
        BigDecimal fatProgressPercent
) {
}
