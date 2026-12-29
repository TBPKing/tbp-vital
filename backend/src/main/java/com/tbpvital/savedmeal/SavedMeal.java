package com.tbpvital.savedmeal;

import com.tbpvital.meal.MealType;
import com.tbpvital.user.UserAccount;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "saved_meals")
public class SavedMeal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealType mealType;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(
            mappedBy = "savedMeal",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<SavedMealItem> items = new ArrayList<>();

    protected SavedMeal() {
    }

    public SavedMeal(
            UserAccount user,
            String name,
            MealType mealType
    ) {
        this.user = user;
        this.name = name;
        this.mealType = mealType;
        this.createdAt = LocalDateTime.now();
    }

    public void addItem(SavedMealItem item) {
        items.add(item);
        item.setSavedMeal(this);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public MealType getMealType() {
        return mealType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<SavedMealItem> getItems() {
        return items;
    }
}
