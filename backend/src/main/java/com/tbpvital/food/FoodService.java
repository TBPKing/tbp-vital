
package com.tbpvital.food;

import com.tbpvital.food.dto.CreateFoodRequest;
import com.tbpvital.food.dto.UpdateFoodRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FoodService {

    private final FoodRepository foodRepository;

    public FoodService(FoodRepository foodRepository) {
        this.foodRepository = foodRepository;
    }

    public List<Food> getAllFoods() {
        return foodRepository.findAll();
    }

    public Food getFoodById(Long id) {
        return foodRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alimentul nu a fost gasit"
                ));
    }

    public Food createFood(CreateFoodRequest request) {
        Food food = new Food(
                request.name(),
                request.calories(),
                request.protein(),
                request.carbohydrates(),
                request.fat()
        );

        return foodRepository.save(food);
    }

    public Food updateFood(Long id, UpdateFoodRequest request) {
        Food food = getFoodById(id);

        food.update(
                request.name(),
                request.calories(),
                request.protein(),
                request.carbohydrates(),
                request.fat()
        );

        return foodRepository.save(food);
    }

    public void deleteFood(Long id) {
        Food food = getFoodById(id);
        foodRepository.delete(food);
    }
}
