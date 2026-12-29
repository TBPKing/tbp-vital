package com.tbpvital.savedmeal;

import com.tbpvital.meal.dto.MealResponse;
import com.tbpvital.savedmeal.dto.AddSavedMealToDiaryRequest;
import com.tbpvital.savedmeal.dto.CreateSavedMealRequest;
import com.tbpvital.savedmeal.dto.SavedMealResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/saved-meals")
public class SavedMealController {

    private final SavedMealService savedMealService;

    public SavedMealController(SavedMealService savedMealService) {
        this.savedMealService = savedMealService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedMealResponse createSavedMeal(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateSavedMealRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return savedMealService.createSavedMeal(userId, request);
    }

    @GetMapping
    public List<SavedMealResponse> getSavedMeals(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return savedMealService.getSavedMeals(userId);
    }

    @GetMapping("/{id}")
    public SavedMealResponse getSavedMeal(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return savedMealService.getSavedMeal(userId, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSavedMeal(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        savedMealService.deleteSavedMeal(userId, id);
    }

    @PostMapping("/{id}/add-to-diary")
    @ResponseStatus(HttpStatus.CREATED)
    public MealResponse addToDiary(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @Valid @RequestBody AddSavedMealToDiaryRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return savedMealService.addToDiary(userId, id, request);
    }
}
