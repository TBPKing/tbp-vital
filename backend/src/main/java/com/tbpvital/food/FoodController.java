
package com.tbpvital.food;

import com.tbpvital.food.dto.CreateFoodRequest;
import com.tbpvital.food.dto.UpdateFoodRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/foods")
public class FoodController {

    private final FoodService foodService;

    public FoodController(FoodService foodService) {
        this.foodService = foodService;
    }

    @GetMapping
    public Page<Food> getFoods(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search
    ) {
        return foodService.getFoods(page, size, search);
    }
@GetMapping("/barcode/{barcode}")
public Food getFoodByBarcode(@PathVariable String barcode) {
    return foodService.getFoodByBarcode(barcode);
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
