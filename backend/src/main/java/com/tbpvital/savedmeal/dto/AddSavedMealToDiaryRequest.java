package com.tbpvital.savedmeal.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AddSavedMealToDiaryRequest(

        @NotNull
        LocalDate mealDate,

        @Size(max = 500)
        String note

) {
}
