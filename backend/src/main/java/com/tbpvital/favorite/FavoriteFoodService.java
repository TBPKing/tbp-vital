package com.tbpvital.favorite;

import com.tbpvital.food.Food;
import com.tbpvital.food.FoodRepository;
import com.tbpvital.user.UserAccount;
import com.tbpvital.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class FavoriteFoodService {

    private final FavoriteFoodRepository favoriteRepository;
    private final FoodRepository foodRepository;
    private final UserRepository userRepository;

    public FavoriteFoodService(
            FavoriteFoodRepository favoriteRepository,
            FoodRepository foodRepository,
            UserRepository userRepository
    ) {
        this.favoriteRepository = favoriteRepository;
        this.foodRepository = foodRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Food> getFavorites(Long userId) {
        return favoriteRepository
                .findAllByUser_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(FavoriteFood::getFood)
                .toList();
    }

    public Food addFavorite(Long userId, Long foodId) {
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizatorul nu a fost gasit"
                ));

        Food food = foodRepository.findById(foodId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alimentul nu a fost gasit"
                ));

        if (!favoriteRepository.existsByUser_IdAndFood_Id(
                userId,
                foodId
        )) {
            favoriteRepository.save(new FavoriteFood(user, food));
        }

        return food;
    }

    public void removeFavorite(Long userId, Long foodId) {
        favoriteRepository.deleteByUser_IdAndFood_Id(userId, foodId);
    }
}
