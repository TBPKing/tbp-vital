package com.tbpvital.profile.dto;

import com.tbpvital.profile.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SaveProfileRequest(

        @NotNull
        @Past
        LocalDate birthDate,

        @NotNull
        Sex sex,

        @NotNull
        @DecimalMin("100.0")
        @DecimalMax("250.0")
        BigDecimal heightCm,

        @NotNull
        @DecimalMin("30.0")
        @DecimalMax("300.0")
        BigDecimal weightKg,

        @NotNull
        ActivityLevel activityLevel,

        @NotNull
        FitnessGoal fitnessGoal

) {
}
