package com.tbpvital.weight.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateWeightRequest(

        @NotNull
        @DecimalMin("30.0")
        @DecimalMax("300.0")
        BigDecimal weightKg,

        @NotNull
        @PastOrPresent
        LocalDate measurementDate

) {
}
