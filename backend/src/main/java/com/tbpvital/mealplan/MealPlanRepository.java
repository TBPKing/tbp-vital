package com.tbpvital.mealplan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealPlanRepository
        extends JpaRepository<MealPlan, Long> {

    List<MealPlan> findAllByUser_IdAndPlannedDateBetweenOrderByPlannedDateAscCreatedAtAsc(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    Optional<MealPlan> findByIdAndUser_Id(
            Long id,
            Long userId
    );
}
