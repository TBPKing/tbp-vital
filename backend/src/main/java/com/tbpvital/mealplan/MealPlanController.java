package com.tbpvital.mealplan;

import com.tbpvital.meal.dto.MealResponse;
import com.tbpvital.mealplan.dto.CreateMealPlanRequest;
import com.tbpvital.mealplan.dto.MealPlanResponse;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/meal-plans")
public class MealPlanController {

    private final MealPlanService mealPlanService;

    public MealPlanController(MealPlanService mealPlanService) {
        this.mealPlanService = mealPlanService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MealPlanResponse create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateMealPlanRequest request
    ) {
        return mealPlanService.create(
                Long.valueOf(jwt.getSubject()),
                request
        );
    }

    @GetMapping
    public List<MealPlanResponse> getPlans(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        return mealPlanService.getPlans(
                Long.valueOf(jwt.getSubject()),
                startDate,
                endDate
        );
    }

    @PostMapping("/{id}/consume")
    public MealResponse consume(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id
    ) {
        return mealPlanService.consume(
                Long.valueOf(jwt.getSubject()),
                id
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id
    ) {
        mealPlanService.delete(
                Long.valueOf(jwt.getSubject()),
                id
        );
    }
}
