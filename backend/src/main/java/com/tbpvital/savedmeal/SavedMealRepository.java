package com.tbpvital.savedmeal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedMealRepository
        extends JpaRepository<SavedMeal, Long> {

    List<SavedMeal> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<SavedMeal> findByIdAndUser_Id(Long id, Long userId);
}
