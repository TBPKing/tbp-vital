package com.tbpvital.mealplan;

import com.tbpvital.meal.dto.MealResponse;
import com.tbpvital.mealplan.dto.CreateMealPlanRequest;
import com.tbpvital.mealplan.dto.MealPlanResponse;
import com.tbpvital.savedmeal.SavedMeal;
import com.tbpvital.savedmeal.SavedMealRepository;
import com.tbpvital.savedmeal.SavedMealService;
import com.tbpvital.savedmeal.dto.AddSavedMealToDiaryRequest;
import com.tbpvital.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class MealPlanService {

    private final MealPlanRepository planRepository;
    private final SavedMealRepository savedMealRepository;
    private final UserRepository userRepository;
    private final SavedMealService savedMealService;

    public MealPlanService(
            MealPlanRepository planRepository,
            SavedMealRepository savedMealRepository,
            UserRepository userRepository,
            SavedMealService savedMealService
    ) {
        this.planRepository = planRepository;
        this.savedMealRepository = savedMealRepository;
        this.userRepository = userRepository;
        this.savedMealService = savedMealService;
    }

    public MealPlanResponse create(
            Long userId,
            CreateMealPlanRequest request
    ) {
        if (request.plannedDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nu poti planifica o masa pentru o data trecuta"
            );
        }

        SavedMeal savedMeal = savedMealRepository
                .findByIdAndUser_Id(request.savedMealId(), userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Masa salvata nu a fost gasita"
                ));

        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizatorul nu a fost gasit"
                ));

        MealPlan plan = new MealPlan(
                user,
                savedMeal,
                request.plannedDate()
        );

        return toResponse(planRepository.save(plan), userId);
    }

    @Transactional(readOnly = true)
    public List<MealPlanResponse> getPlans(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Data de inceput trebuie sa fie inaintea datei de sfarsit"
            );
        }

        if (startDate.until(endDate).getDays() > 90) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Intervalul maxim este de 90 de zile"
            );
        }

        return planRepository
                .findAllByUser_IdAndPlannedDateBetweenOrderByPlannedDateAscCreatedAtAsc(
                        userId,
                        startDate,
                        endDate
                )
                .stream()
                .map(plan -> toResponse(plan, userId))
                .toList();
    }

    public MealResponse consume(Long userId, Long planId) {
        MealPlan plan = findUserPlan(userId, planId);

        if (plan.getConsumedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Aceasta masa a fost deja inregistrata"
            );
        }

        if (plan.getPlannedDate().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nu poti consuma o masa planificata pentru o zi viitoare"
            );
        }

        MealResponse meal = savedMealService.addToDiary(
                userId,
                plan.getSavedMeal().getId(),
                new AddSavedMealToDiaryRequest(
                        plan.getPlannedDate(),
                        "Adaugata din planificare"
                )
        );

        plan.markConsumed(meal.id());
        planRepository.save(plan);

        return meal;
    }

    public void delete(Long userId, Long planId) {
        MealPlan plan = findUserPlan(userId, planId);
        planRepository.delete(plan);
    }

    private MealPlan findUserPlan(Long userId, Long planId) {
        return planRepository.findByIdAndUser_Id(planId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Planificarea nu a fost gasita"
                ));
    }

    private MealPlanResponse toResponse(
            MealPlan plan,
            Long userId
    ) {
        return new MealPlanResponse(
                plan.getId(),
                plan.getPlannedDate(),
                plan.getCreatedAt(),
                plan.getConsumedAt(),
                plan.getDiaryMealId(),
                savedMealService.getSavedMeal(
                        userId,
                        plan.getSavedMeal().getId()
                )
        );
    }
}
