
package com.tbpvital.nutrition.dto;

import com.tbpvital.nutrition.GoalSource;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NutritionHistoryDayResponse(

        LocalDate date,

        BigDecimal consumedCalories,
        BigDecimal consumedProtein,
        BigDecimal consumedCarbohydrates,
        BigDecimal consumedFat,

        BigDecimal targetCalories,
        BigDecimal targetProtein,
        BigDecimal targetCarbohydrates,
        BigDecimal targetFat,

        GoalSource targetSource
) {
}
