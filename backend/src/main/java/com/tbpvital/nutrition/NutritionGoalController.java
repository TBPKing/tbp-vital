package com.tbpvital.nutrition;

import com.tbpvital.nutrition.dto.NutritionGoalResponse;
import com.tbpvital.nutrition.dto.UpdateNutritionGoalRequest;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/nutrition/goals")
public class NutritionGoalController {

    private final NutritionGoalService goalService;

    public NutritionGoalController(NutritionGoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public NutritionGoalResponse getGoals(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        return goalService.getGoals(userId);
    }

    @PostMapping("/calculate")
    public NutritionGoalResponse calculateGoals(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        return goalService.calculateGoals(userId);
    }

    @PostMapping("/reset")
    public NutritionGoalResponse resetGoals(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        return goalService.resetGoalsToAutomatic(userId);
    }

    @PutMapping
    public NutritionGoalResponse updateGoals(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateNutritionGoalRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        return goalService.updateGoals(userId, request);
    }
}
