package com.tbpvital.meal;

import com.tbpvital.meal.dto.AddMealItemRequest;
import com.tbpvital.meal.dto.CreateMealRequest;
import com.tbpvital.meal.dto.MealResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/meals")
public class MealController {

    private final MealService mealService;

    public MealController(MealService mealService) {
        this.mealService = mealService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MealResponse createMeal(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateMealRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return mealService.createMeal(userId, request);
    }

    @GetMapping
    public List<MealResponse> getMeals(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam LocalDate date
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return mealService.getMeals(userId, date);
    }

    @PostMapping("/{mealId}/items")
    public MealResponse addItem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long mealId,
            @Valid @RequestBody AddMealItemRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return mealService.addItem(userId, mealId, request);
    }

    @DeleteMapping("/{mealId}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long mealId,
            @PathVariable Long itemId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        mealService.removeItem(userId, mealId, itemId);
    }

    @DeleteMapping("/{mealId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMeal(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long mealId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        mealService.deleteMeal(userId, mealId);
    }
}
