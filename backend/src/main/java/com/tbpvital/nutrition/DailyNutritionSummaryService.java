package com.tbpvital.nutrition;

import com.tbpvital.meal.MealService;
import com.tbpvital.meal.dto.MealResponse;
import com.tbpvital.nutrition.dto.DailyNutritionSummaryResponse;
import com.tbpvital.nutrition.dto.NutritionGoalResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class DailyNutritionSummaryService {

    private final MealService mealService;
    private final NutritionGoalService goalService;

    public DailyNutritionSummaryService(
            MealService mealService,
            NutritionGoalService goalService
    ) {
        this.mealService = mealService;
        this.goalService = goalService;
    }

    @Transactional(readOnly = true)
    public DailyNutritionSummaryResponse getDailySummary(
            Long userId,
            LocalDate date
    ) {
        List<MealResponse> meals = mealService.getMeals(userId, date);

        NutritionGoalResponse goals = goalService.getGoals(userId);

        BigDecimal consumedCalories = sumCalories(meals);
        BigDecimal consumedProtein = sumProtein(meals);
        BigDecimal consumedCarbohydrates = sumCarbohydrates(meals);
        BigDecimal consumedFat = sumFat(meals);

        return new DailyNutritionSummaryResponse(
                date,

                consumedCalories,
                goals.targetCalories(),
                goals.targetCalories().subtract(consumedCalories),
                calculatePercentage(consumedCalories, goals.targetCalories()),

                consumedProtein,
                goals.targetProtein(),
                goals.targetProtein().subtract(consumedProtein),
                calculatePercentage(consumedProtein, goals.targetProtein()),

                consumedCarbohydrates,
                goals.targetCarbohydrates(),
                goals.targetCarbohydrates().subtract(consumedCarbohydrates),
                calculatePercentage(consumedCarbohydrates, goals.targetCarbohydrates()),

                consumedFat,
                goals.targetFat(),
                goals.targetFat().subtract(consumedFat),
                calculatePercentage(consumedFat, goals.targetFat())
        );
    }

    private BigDecimal sumCalories(List<MealResponse> meals) {
        return meals.stream()
                .map(MealResponse::totalCalories)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumProtein(List<MealResponse> meals) {
        return meals.stream()
                .map(MealResponse::totalProtein)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumCarbohydrates(List<MealResponse> meals) {
        return meals.stream()
                .map(MealResponse::totalCarbohydrates)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumFat(List<MealResponse> meals) {
        return meals.stream()
                .map(MealResponse::totalFat)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculatePercentage(
            BigDecimal consumed,
            BigDecimal target
    ) {
        if (target.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return consumed.multiply(BigDecimal.valueOf(100))
                .divide(target, 1, RoundingMode.HALF_UP);
    }
}
