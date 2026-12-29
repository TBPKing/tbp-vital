package com.tbpvital.favorite;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FavoriteFoodRepository
        extends JpaRepository<FavoriteFood, Long> {

    boolean existsByUser_IdAndFood_Id(Long userId, Long foodId);

    List<FavoriteFood> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    void deleteByUser_IdAndFood_Id(Long userId, Long foodId);
}
