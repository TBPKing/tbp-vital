package com.tbpvital.savedmeal;

import com.tbpvital.food.Food;
import com.tbpvital.food.FoodRepository;
import com.tbpvital.meal.Meal;
import com.tbpvital.meal.MealItem;
import com.tbpvital.meal.MealRepository;
import com.tbpvital.meal.MealService;
import com.tbpvital.meal.dto.MealResponse;
import com.tbpvital.savedmeal.dto.*;
import com.tbpvital.user.UserAccount;
import com.tbpvital.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.function.Function;

@Service
@Transactional
public class SavedMealService {

    private final SavedMealRepository savedMealRepository;
    private final FoodRepository foodRepository;
    private final UserRepository userRepository;
    private final MealRepository mealRepository;
    private final MealService mealService;

    public SavedMealService(
            SavedMealRepository savedMealRepository,
            FoodRepository foodRepository,
            UserRepository userRepository,
            MealRepository mealRepository,
            MealService mealService
    ) {
        this.savedMealRepository = savedMealRepository;
        this.foodRepository = foodRepository;
        this.userRepository = userRepository;
        this.mealRepository = mealRepository;
        this.mealService = mealService;
    }

    public SavedMealResponse createSavedMeal(
            Long userId,
            CreateSavedMealRequest request
    ) {
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizatorul nu a fost gasit"
                ));

        SavedMeal savedMeal = new SavedMeal(
                user,
                request.name().trim(),
                request.mealType()
        );

        for (SavedMealItemRequest itemRequest : request.items()) {
            Food food = foodRepository.findById(itemRequest.foodId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Alimentul cu ID-ul " +
                                    itemRequest.foodId() +
                                    " nu a fost gasit"
                    ));

            savedMeal.addItem(new SavedMealItem(
                    food,
                    itemRequest.quantityGrams()
            ));
        }

        return toResponse(savedMealRepository.save(savedMeal));
    }

    @Transactional(readOnly = true)
    public List<SavedMealResponse> getSavedMeals(Long userId) {
        return savedMealRepository
                .findAllByUser_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SavedMealResponse getSavedMeal(Long userId, Long savedMealId) {
        return toResponse(findUserSavedMeal(userId, savedMealId));
    }

    public void deleteSavedMeal(Long userId, Long savedMealId) {
        SavedMeal savedMeal = findUserSavedMeal(userId, savedMealId);
        savedMealRepository.delete(savedMeal);
    }

    public MealResponse addToDiary(
            Long userId,
            Long savedMealId,
            AddSavedMealToDiaryRequest request
    ) {
        SavedMeal savedMeal = findUserSavedMeal(userId, savedMealId);

        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizatorul nu a fost gasit"
                ));

        Meal meal = new Meal(
                user,
                savedMeal.getMealType(),
                request.mealDate(),
                request.note()
        );

        for (SavedMealItem savedItem : savedMeal.getItems()) {
            MealItem mealItem = new MealItem(
                    savedItem.getFood(),
                    savedItem.getQuantityGrams(),
                    savedItem.getCaloriesPer100g(),
                    savedItem.getProteinPer100g(),
                    savedItem.getCarbohydratesPer100g(),
                    savedItem.getFatPer100g()
            );

            meal.addItem(mealItem);
        }

        Meal savedDiaryMeal = mealRepository.save(meal);

        return mealService.getMealResponseForSavedMeal(savedDiaryMeal);
    }

    private SavedMeal findUserSavedMeal(
            Long userId,
            Long savedMealId
    ) {
        return savedMealRepository
                .findByIdAndUser_Id(savedMealId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Masa salvata nu a fost gasita"
                ));
    }

    private SavedMealResponse toResponse(SavedMeal savedMeal) {
        List<SavedMealItemResponse> items = savedMeal.getItems()
                .stream()
                .map(this::toItemResponse)
                .toList();

        return new SavedMealResponse(
                savedMeal.getId(),
                savedMeal.getName(),
                savedMeal.getMealType(),
                savedMeal.getCreatedAt(),
                items,
                sum(items, SavedMealItemResponse::calories),
                sum(items, SavedMealItemResponse::protein),
                sum(items, SavedMealItemResponse::carbohydrates),
                sum(items, SavedMealItemResponse::fat)
        );
    }

    private SavedMealItemResponse toItemResponse(SavedMealItem item) {
        BigDecimal multiplier = item.getQuantityGrams()
                .divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);

        return new SavedMealItemResponse(
                item.getFood().getId(),
                item.getFoodName(),
                item.getQuantityGrams(),
                calculate(item.getCaloriesPer100g(), multiplier),
                calculate(item.getProteinPer100g(), multiplier),
                calculate(item.getCarbohydratesPer100g(), multiplier),
                calculate(item.getFatPer100g(), multiplier)
        );
    }

    private BigDecimal calculate(
            BigDecimal valuePer100g,
            BigDecimal multiplier
    ) {
        return valuePer100g
                .multiply(multiplier)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal sum(
            List<SavedMealItemResponse> items,
            Function<SavedMealItemResponse, BigDecimal> getter
    ) {
        return items.stream()
                .map(getter)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
