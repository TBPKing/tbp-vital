
package com.tbpvital.meal;

import com.tbpvital.nutrition.DailyNutritionAggregateProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealRepository extends JpaRepository<Meal, Long> {

    List<Meal> findAllByUser_IdAndMealDateOrderByCreatedAtAsc(
            Long userId,
            LocalDate mealDate
    );

    Optional<Meal> findByIdAndUser_Id(Long mealId, Long userId);

    @Query(value = """
            SELECT
                m.meal_date AS "date",
                COALESCE(
                    SUM(ROUND(mi.calories_per100g * mi.quantity_grams / 100, 2)),
                    0.00
                ) AS "consumedCalories",
                COALESCE(
                    SUM(ROUND(mi.protein_per100g * mi.quantity_grams / 100, 2)),
                    0.00
                ) AS "consumedProtein",
                COALESCE(
                    SUM(ROUND(mi.carbohydrates_per100g * mi.quantity_grams / 100, 2)),
                    0.00
                ) AS "consumedCarbohydrates",
                COALESCE(
                    SUM(ROUND(mi.fat_per100g * mi.quantity_grams / 100, 2)),
                    0.00
                ) AS "consumedFat"
            FROM meals m
            INNER JOIN meal_items mi ON mi.meal_id = m.id
            WHERE m.user_id = :userId
              AND m.meal_date BETWEEN :startDate AND :endDate
            GROUP BY m.meal_date
            ORDER BY m.meal_date
            """, nativeQuery = true)
    List<DailyNutritionAggregateProjection> findNutritionHistory(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
