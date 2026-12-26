package com.tbpvital.nutrition;

import com.tbpvital.nutrition.dto.DailyNutritionSummaryResponse;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/nutrition/summary")
public class DailyNutritionSummaryController {

    private final DailyNutritionSummaryService summaryService;

    public DailyNutritionSummaryController(
            DailyNutritionSummaryService summaryService
    ) {
        this.summaryService = summaryService;
    }

    @GetMapping
    public DailyNutritionSummaryResponse getDailySummary(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        if (date == null) {
            date = LocalDate.now();
        }

        return summaryService.getDailySummary(userId, date);
    }
}
