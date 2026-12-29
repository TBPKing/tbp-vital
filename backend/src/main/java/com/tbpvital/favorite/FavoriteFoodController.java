package com.tbpvital.favorite;

import com.tbpvital.food.Food;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteFoodController {

    private final FavoriteFoodService favoriteService;

    public FavoriteFoodController(FavoriteFoodService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public List<Food> getFavorites(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        return favoriteService.getFavorites(userId);
    }

    @PostMapping("/{foodId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Food addFavorite(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long foodId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        return favoriteService.addFavorite(userId, foodId);
    }

    @DeleteMapping("/{foodId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long foodId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        favoriteService.removeFavorite(userId, foodId);
    }
}
