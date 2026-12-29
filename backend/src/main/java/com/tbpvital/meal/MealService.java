package com.tbpvital.meal;

import com.tbpvital.food.Food;
import com.tbpvital.food.FoodRepository;
import com.tbpvital.meal.dto.AddMealItemRequest;
import com.tbpvital.meal.dto.CreateMealRequest;
import com.tbpvital.meal.dto.MealItemResponse;
import com.tbpvital.meal.dto.MealResponse;
import com.tbpvital.user.UserAccount;
import com.tbpvital.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class MealService {

    private final MealRepository mealRepository;
    private final MealItemRepository mealItemRepository;
    private final FoodRepository foodRepository;
    private final UserRepository userRepository;

    public MealService(
            MealRepository mealRepository,
            MealItemRepository mealItemRepository,
            FoodRepository foodRepository,
            UserRepository userRepository
    ) {
        this.mealRepository = mealRepository;
        this.mealItemRepository = mealItemRepository;
        this.foodRepository = foodRepository;
        this.userRepository = userRepository;
    }

    public MealResponse createMeal(
            Long userId,
            CreateMealRequest request
    ) {
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizatorul nu a fost gasit"
                ));

        Meal meal = new Meal(
                user,
                request.mealType(),
                request.mealDate(),
                request.note()
        );

        return toResponse(mealRepository.save(meal));
    }

    public MealResponse addItem(
            Long userId,
            Long mealId,
            AddMealItemRequest request
    ) {
        Meal meal = findUserMeal(userId, mealId);

        Food food = foodRepository.findById(request.foodId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alimentul nu a fost gasit"
                ));

        MealItem item = new MealItem(
                food,
                request.quantityGrams(),
                food.getCalories(),
                food.getProtein(),
                food.getCarbohydrates(),
                food.getFat()
        );

        meal.addItem(item);

        return toResponse(mealRepository.save(meal));
    }

    @Transactional(readOnly = true)
    public List<MealResponse> getMeals(
            Long userId,
            LocalDate date
    ) {
        return mealRepository
                .findAllByUser_IdAndMealDateOrderByCreatedAtAsc(
                        userId,
                        date
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public void removeItem(
            Long userId,
            Long mealId,
            Long itemId
    ) {
        Meal meal = findUserMeal(userId, mealId);

        MealItem item = meal.getItems()
                .stream()
                .filter(current -> current.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alimentul nu a fost gasit in aceasta masa"
                ));

        meal.removeItem(item);
        mealRepository.save(meal);
    }

    public void deleteMeal(Long userId, Long mealId) {
        Meal meal = findUserMeal(userId, mealId);
        mealRepository.delete(meal);
    }

    private Meal findUserMeal(Long userId, Long mealId) {
        return mealRepository.findByIdAndUser_Id(mealId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Masa nu a fost gasita"
                ));
    }

    @Transactional(readOnly = true)
    public MealResponse getMealResponseForSavedMeal(Meal meal) {
        return toResponse(meal);
    }

    private MealResponse toResponse(Meal meal) {

        List<MealItemResponse> items = meal.getItems()
                .stream()
                .map(this::toItemResponse)
                .toList();

        BigDecimal totalCalories = sum(items, MealItemResponse::calories);
        BigDecimal totalProtein = sum(items, MealItemResponse::protein);
        BigDecimal totalCarbohydrates = sum(
                items,
                MealItemResponse::carbohydrates
        );
        BigDecimal totalFat = sum(items, MealItemResponse::fat);

        return new MealResponse(
                meal.getId(),
                meal.getMealType(),
                meal.getMealDate(),
                meal.getNote(),
                meal.getCreatedAt(),
                items,
                totalCalories,
                totalProtein,
                totalCarbohydrates,
                totalFat
        );
    }

    private MealItemResponse toItemResponse(MealItem item) {

        BigDecimal multiplier = item.getQuantityGrams()
                .divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);

        return new MealItemResponse(
                item.getId(),
                item.getFood().getId(),
                item.getFood().getName(),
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
            List<MealItemResponse> items,
            java.util.function.Function<MealItemResponse, BigDecimal> getter
    ) {
        return items.stream()
                .map(getter)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
