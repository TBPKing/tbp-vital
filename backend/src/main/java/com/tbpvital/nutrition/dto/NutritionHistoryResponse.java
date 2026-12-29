
package com.tbpvital.nutrition.dto;

import java.time.LocalDate;
import java.util.List;

public record NutritionHistoryResponse(
        LocalDate startDate,
        LocalDate endDate,
        List<NutritionHistoryDayResponse> days
) {
}
