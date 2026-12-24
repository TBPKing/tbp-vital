package com.tbpvital.meal;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MealItemRepository
        extends JpaRepository<MealItem, Long> {
}
