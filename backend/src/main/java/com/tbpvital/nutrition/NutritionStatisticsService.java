package com.tbpvital.nutrition;

import com.tbpvital.meal.MealItemRepository;
import com.tbpvital.meal.TopFoodProjection;
import com.tbpvital.nutrition.dto.NutritionHistoryDayResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class NutritionStatisticsService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal LOWER_LIMIT = new BigDecimal("0.90");
    private static final BigDecimal UPPER_LIMIT = new BigDecimal("1.10");

    private final NutritionHistoryService historyService;
    private final MealItemRepository mealItemRepository;

    public NutritionStatisticsService(
            NutritionHistoryService historyService,
            MealItemRepository mealItemRepository
    ) {
        this.historyService = historyService;
        this.mealItemRepository = mealItemRepository;
    }

    @Transactional(readOnly = true)
    public NutritionStatisticsResponse getStatistics(
            Long userId,
            int requestedDays
    ) {
        if (requestedDays != 7 && requestedDays != 30) {
            throw new IllegalArgumentException(
                    "Intervalul trebuie sa fie de 7 sau 30 de zile"
            );
        }

        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(requestedDays - 1L);

        List<NutritionHistoryDayResponse> days =
                historyService.getHistory(userId, startDate, endDate)
                        .days();

        BigDecimal calories = ZERO;
        BigDecimal protein = ZERO;
        BigDecimal carbohydrates = ZERO;
        BigDecimal fat = ZERO;

        int trackedDays = 0;
        int daysWithGoal = 0;
        int daysWithinGoal = 0;

        for (NutritionHistoryDayResponse day : days) {
            calories = calories.add(day.consumedCalories());
            protein = protein.add(day.consumedProtein());
            carbohydrates = carbohydrates.add(day.consumedCarbohydrates());
            fat = fat.add(day.consumedFat());

            boolean tracked = day.consumedCalories().compareTo(ZERO) > 0;

            if (tracked) {
                trackedDays++;
            }

            if (day.targetCalories() != null) {
                daysWithGoal++;

                BigDecimal minimum = day.targetCalories()
                        .multiply(LOWER_LIMIT);

                BigDecimal maximum = day.targetCalories()
                        .multiply(UPPER_LIMIT);

                if (day.consumedCalories().compareTo(minimum) >= 0
                        && day.consumedCalories().compareTo(maximum) <= 0) {
                    daysWithinGoal++;
                }
            }
        }

        BigDecimal divisor = BigDecimal.valueOf(requestedDays);

        BigDecimal compliance = daysWithGoal == 0
                ? ZERO
                : BigDecimal.valueOf(daysWithinGoal)
                        .multiply(new BigDecimal("100"))
                        .divide(
                                BigDecimal.valueOf(daysWithGoal),
                                2,
                                RoundingMode.HALF_UP
                        );

        List<NutritionStatisticsResponse.TopFoodResponse> topFoods =
                mealItemRepository.findTopFoods(
                        userId,
                        startDate,
                        endDate
                )
                .stream()
                .limit(5)
                .map(this::toTopFood)
                .toList();

        return new NutritionStatisticsResponse(
                startDate,
                endDate,
                requestedDays,
                trackedDays,
                daysWithGoal,
                daysWithinGoal,
                compliance,
                average(calories, divisor),
                average(protein, divisor),
                average(carbohydrates, divisor),
                average(fat, divisor),
                topFoods,
                days
        );
    }

    private BigDecimal average(BigDecimal total, BigDecimal divisor) {
        return total.divide(divisor, 2, RoundingMode.HALF_UP);
    }

    private NutritionStatisticsResponse.TopFoodResponse toTopFood(
            TopFoodProjection food
    ) {
        return new NutritionStatisticsResponse.TopFoodResponse(
                food.getFoodName(),
                food.getQuantityGrams(),
                food.getOccurrences()
        );
    }
}
