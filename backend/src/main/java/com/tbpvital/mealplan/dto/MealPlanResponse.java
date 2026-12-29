package com.tbpvital.mealplan.dto;

import com.tbpvital.savedmeal.dto.SavedMealResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record MealPlanResponse(
        Long id,
        LocalDate plannedDate,
        LocalDateTime createdAt,
        LocalDateTime consumedAt,
        Long diaryMealId,
        SavedMealResponse savedMeal
) {
}
