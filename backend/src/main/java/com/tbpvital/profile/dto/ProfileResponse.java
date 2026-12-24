package com.tbpvital.profile.dto;

import com.tbpvital.profile.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProfileResponse(
        Long id,
        LocalDate birthDate,
        Sex sex,
        BigDecimal heightCm,
        BigDecimal weightKg,
        ActivityLevel activityLevel,
        FitnessGoal fitnessGoal
) {
}
