package com.tbpvital.weight.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record WeightResponse(
        Long id,
        BigDecimal weightKg,
        LocalDate measurementDate,
        LocalDateTime createdAt
) {
}
