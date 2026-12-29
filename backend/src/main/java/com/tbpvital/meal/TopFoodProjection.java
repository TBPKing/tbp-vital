package com.tbpvital.meal;

import java.math.BigDecimal;

public interface TopFoodProjection {
    String getFoodName();
    BigDecimal getQuantityGrams();
    Long getOccurrences();
}
