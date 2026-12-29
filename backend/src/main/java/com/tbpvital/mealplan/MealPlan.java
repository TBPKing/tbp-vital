package com.tbpvital.mealplan;

import com.tbpvital.savedmeal.SavedMeal;
import com.tbpvital.user.UserAccount;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "meal_plans")
public class MealPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "saved_meal_id", nullable = false)
    private SavedMeal savedMeal;

    @Column(name = "planned_date", nullable = false)
    private LocalDate plannedDate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "consumed_at")
    private LocalDateTime consumedAt;

    @Column(name = "diary_meal_id")
    private Long diaryMealId;

    protected MealPlan() {
    }

    public MealPlan(
            UserAccount user,
            SavedMeal savedMeal,
            LocalDate plannedDate
    ) {
        this.user = user;
        this.savedMeal = savedMeal;
        this.plannedDate = plannedDate;
        this.createdAt = LocalDateTime.now();
    }

    public void markConsumed(Long diaryMealId) {
        if (consumedAt != null) {
            throw new IllegalStateException(
                    "Masa planificata a fost deja consumata"
            );
        }

        this.consumedAt = LocalDateTime.now();
        this.diaryMealId = diaryMealId;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getUser() {
        return user;
    }

    public SavedMeal getSavedMeal() {
        return savedMeal;
    }

    public LocalDate getPlannedDate() {
        return plannedDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getConsumedAt() {
        return consumedAt;
    }

    public Long getDiaryMealId() {
        return diaryMealId;
    }
}
