
package com.tbpvital.food;

import com.tbpvital.food.dto.CreateFoodRequest;
import com.tbpvital.food.dto.UpdateFoodRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/foods")
public class FoodController {

    private final FoodService foodService;

    public FoodController(FoodService foodService) {
        this.foodService = foodService;
    }

    @GetMapping
    public List<Food> getAllFoods() {
        return foodService.getAllFoods();
    }

    @GetMapping("/{id}")
    public Food getFoodById(@PathVariable Long id) {
        return foodService.getFoodById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Food createFood(@Valid @RequestBody CreateFoodRequest request) {
        return foodService.createFood(request);
    }

    @PutMapping("/{id}")
    public Food updateFood(
            @PathVariable Long id,
            @Valid @RequestBody UpdateFoodRequest request
    ) {
        return foodService.updateFood(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFood(@PathVariable Long id) {
        foodService.deleteFood(id);
    }
}
