
package com.tbpvital.nutrition;

import com.tbpvital.meal.MealRepository;
import com.tbpvital.nutrition.dto.NutritionHistoryDayResponse;
import com.tbpvital.nutrition.dto.NutritionHistoryResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class NutritionHistoryService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final MealRepository mealRepository;
    private final NutritionGoalHistoryRepository historyRepository;

    public NutritionHistoryService(
            MealRepository mealRepository,
            NutritionGoalHistoryRepository historyRepository
    ) {
        this.mealRepository = mealRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional(readOnly = true)
    public NutritionHistoryResponse getHistory(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    ) {

        // Preluam consumul nutritional agregat pentru fiecare zi.
        List<DailyNutritionAggregateProjection> aggregates =
                mealRepository.findNutritionHistory(
                        userId,
                        startDate,
                        endDate
                );

        Map<LocalDate, DailyNutritionAggregateProjection> dailyData =
                new HashMap<>();

        for (DailyNutritionAggregateProjection aggregate : aggregates) {
            dailyData.put(aggregate.getDate(), aggregate);
        }

        // Cautam ultima versiune a obiectivelor existenta
        // pana la inceputul intervalului.
        LocalDateTime startOfRange = startDate.atStartOfDay();

        Optional<NutritionGoalHistory> initialGoal =
                historyRepository
                        .findFirstByUser_IdAndEffectiveAtLessThanEqualOrderByEffectiveAtDescIdDesc(
                                userId,
                                startOfRange
                        );

        // Preluam toate modificarile obiectivelor din interval.
        LocalDateTime endOfRange = endDate.atTime(LocalTime.MAX);

        List<NutritionGoalHistory> goalChanges =
                historyRepository
                        .findAllByUser_IdAndEffectiveAtAfterAndEffectiveAtLessThanEqualOrderByEffectiveAtAscIdAsc(
                                userId,
                                startOfRange,
                                endOfRange
                        );

        // Obiectivul activ la inceputul intervalului.
        NutritionGoalHistory activeGoal = initialGoal.orElse(null);

        List<NutritionHistoryDayResponse> days = new ArrayList<>();

        int goalIndex = 0;

        // Construim cate o inregistrare pentru fiecare zi.
        for (
                LocalDate date = startDate;
                !date.isAfter(endDate);
                date = date.plusDays(1)
        ) {

            LocalDateTime endOfDay = date.atTime(LocalTime.MAX);

            // Aplicam toate modificarile obiectivelor
            // inregistrate pana la sfarsitul zilei curente.
            while (
                    goalIndex < goalChanges.size()
                    && !goalChanges.get(goalIndex)
                            .getEffectiveAt()
                            .isAfter(endOfDay)
            ) {
                activeGoal = goalChanges.get(goalIndex);
                goalIndex++;
            }

            // Datele nutritionale consumate in ziua curenta.
            DailyNutritionAggregateProjection aggregate =
                    dailyData.get(date);

            BigDecimal consumedCalories = ZERO;
            BigDecimal consumedProtein = ZERO;
            BigDecimal consumedCarbohydrates = ZERO;
            BigDecimal consumedFat = ZERO;

            if (aggregate != null) {
                consumedCalories = aggregate.getConsumedCalories();
                consumedProtein = aggregate.getConsumedProtein();
                consumedCarbohydrates =
                        aggregate.getConsumedCarbohydrates();
                consumedFat = aggregate.getConsumedFat();
            }

            // Obiectivele pot fi null daca nu exista istoric
            // disponibil pentru ziua respectiva.
            BigDecimal targetCalories = null;
            BigDecimal targetProtein = null;
            BigDecimal targetCarbohydrates = null;
            BigDecimal targetFat = null;
            GoalSource targetSource = null;

            if (activeGoal != null) {
                targetCalories = activeGoal.getTargetCalories();
                targetProtein = activeGoal.getTargetProtein();
                targetCarbohydrates =
                        activeGoal.getTargetCarbohydrates();
                targetFat = activeGoal.getTargetFat();
                targetSource = activeGoal.getSource();
            }

            days.add(
                    new NutritionHistoryDayResponse(
                            date,
                            consumedCalories,
                            consumedProtein,
                            consumedCarbohydrates,
                            consumedFat,
                            targetCalories,
                            targetProtein,
                            targetCarbohydrates,
                            targetFat,
                            targetSource
                    )
            );
        }

        return new NutritionHistoryResponse(
                startDate,
                endDate,
                days
        );
    }
}
