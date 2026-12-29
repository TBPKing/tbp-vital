package com.tbpvital.favorite;

import com.tbpvital.food.Food;
import com.tbpvital.user.UserAccount;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "user_favorite_foods",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_user_favorite_foods_user_food",
                columnNames = {"user_id", "food_id"}
        )
)
public class FavoriteFood {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_id", nullable = false)
    private Food food;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected FavoriteFood() {
    }

    public FavoriteFood(UserAccount user, Food food) {
        this.user = user;
        this.food = food;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Food getFood() {
        return food;
    }
}
