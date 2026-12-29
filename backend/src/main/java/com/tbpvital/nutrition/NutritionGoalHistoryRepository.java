
package com.tbpvital.nutrition;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NutritionGoalHistoryRepository
        extends JpaRepository<NutritionGoalHistory, Long> {

    Optional<NutritionGoalHistory>
    findFirstByUser_IdAndEffectiveAtLessThanEqualOrderByEffectiveAtDescIdDesc(
            Long userId,
            LocalDateTime effectiveAt
    );

    List<NutritionGoalHistory>
    findAllByUser_IdAndEffectiveAtAfterAndEffectiveAtLessThanEqualOrderByEffectiveAtAscIdAsc(
            Long userId,
            LocalDateTime start,
            LocalDateTime end
    );
}
