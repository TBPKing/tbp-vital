
package com.tbpvital.nutrition;

import com.tbpvital.nutrition.dto.NutritionHistoryResponse;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/nutrition/history")
public class NutritionHistoryController {

    private static final long MAX_RANGE_DAYS = 90;

    private final NutritionHistoryService historyService;

    public NutritionHistoryController(
            NutritionHistoryService historyService
    ) {
        this.historyService = historyService;
    }

    @GetMapping
    public NutritionHistoryResponse getHistory(
            @AuthenticationPrincipal Jwt jwt,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Data de inceput trebuie sa fie inaintea datei de sfarsit"
            );
        }

        long daysBetween = ChronoUnit.DAYS.between(
                startDate,
                endDate
        );

        if (daysBetween >= MAX_RANGE_DAYS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Intervalul maxim permis este de 90 de zile"
            );
        }

        Long userId = Long.valueOf(jwt.getSubject());

        return historyService.getHistory(
                userId,
                startDate,
                endDate
        );
    }
}
