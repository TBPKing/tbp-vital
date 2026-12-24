package com.tbpvital.meal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealRepository extends JpaRepository<Meal, Long> {

    List<Meal> findAllByUser_IdAndMealDateOrderByCreatedAtAsc(
            Long userId,
            LocalDate mealDate
    );

    Optional<Meal> findByIdAndUser_Id(Long mealId, Long userId);
}
