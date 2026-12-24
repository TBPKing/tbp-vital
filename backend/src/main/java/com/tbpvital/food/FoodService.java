
package com.tbpvital.food;

import com.tbpvital.food.dto.CreateFoodRequest;
import com.tbpvital.food.dto.UpdateFoodRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FoodService {

    private final FoodRepository foodRepository;

    public FoodService(FoodRepository foodRepository) {
        this.foodRepository = foodRepository;
    }

    public Page<Food> getFoods(int page, int size, String search) {

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Numarul paginii nu poate fi negativ"
            );
        }

        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Dimensiunea paginii trebuie sa fie intre 1 si 100"
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("name"),
                        Sort.Order.asc("id")
                )
        );

        if (search == null || search.isBlank()) {
            return foodRepository.findAll(pageable);
        }

        return foodRepository.findByNameContainingIgnoreCase(
                search.trim(),
                pageable
        );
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
public Food getFoodByBarcode(String barcode) {
    return foodRepository.findByBarcode(barcode)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Nu exista niciun aliment cu acest cod de bare"
            ));
}
}
