package com.tbpvital.nutrition;

import com.tbpvital.nutrition.dto.NutritionHistoryDayResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record NutritionStatisticsResponse(
        LocalDate startDate,
        LocalDate endDate,
        int totalDays,
        int trackedDays,
        int daysWithCalorieGoal,
        int daysWithinCalorieGoal,
        BigDecimal goalCompliancePercentage,
        BigDecimal averageCalories,
        BigDecimal averageProtein,
        BigDecimal averageCarbohydrates,
        BigDecimal averageFat,
        List<TopFoodResponse> topFoods,
        List<NutritionHistoryDayResponse> dailyData
) {
    public record TopFoodResponse(
            String foodName,
            BigDecimal quantityGrams,
            Long occurrences
    ) {
    }
}
