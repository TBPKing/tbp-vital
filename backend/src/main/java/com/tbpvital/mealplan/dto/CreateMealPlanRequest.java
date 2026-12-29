package com.tbpvital.mealplan.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateMealPlanRequest(
        @NotNull Long savedMealId,
        @NotNull LocalDate plannedDate
) {
}
