package com.tbpvital.nutrition;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/nutrition/statistics")
public class NutritionStatisticsController {

    private final NutritionStatisticsService statisticsService;

    public NutritionStatisticsController(
            NutritionStatisticsService statisticsService
    ) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public NutritionStatisticsResponse getStatistics(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "7") int days
    ) {
        if (days != 7 && days != 30) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sunt permise doar intervalele de 7 sau 30 de zile"
            );
        }

        return statisticsService.getStatistics(
                Long.valueOf(jwt.getSubject()),
                days
        );
    }
}
