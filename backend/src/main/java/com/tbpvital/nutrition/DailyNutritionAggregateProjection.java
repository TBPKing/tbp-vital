
package com.tbpvital.nutrition;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface DailyNutritionAggregateProjection {

    LocalDate getDate();

    BigDecimal getConsumedCalories();

    BigDecimal getConsumedProtein();

    BigDecimal getConsumedCarbohydrates();

    BigDecimal getConsumedFat();
}
