package com.tbpvital.meal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface MealItemRepository
        extends JpaRepository<MealItem, Long> {

    @Query("""
            SELECT
                f.name AS foodName,
                SUM(mi.quantityGrams) AS quantityGrams,
                COUNT(mi.id) AS occurrences
            FROM MealItem mi
            JOIN mi.food f
            JOIN mi.meal m
            WHERE m.user.id = :userId
              AND m.mealDate BETWEEN :startDate AND :endDate
            GROUP BY f.id, f.name
            ORDER BY SUM(mi.quantityGrams) DESC
            """)
    List<TopFoodProjection> findTopFoods(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
