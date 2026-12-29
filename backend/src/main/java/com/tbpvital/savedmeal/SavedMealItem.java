package com.tbpvital.savedmeal;

import com.tbpvital.food.Food;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "saved_meal_items")
public class SavedMealItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "saved_meal_id", nullable = false)
    private SavedMeal savedMeal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_id", nullable = false)
    private Food food;

    @Column(nullable = false, length = 150)
    private String foodName;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal quantityGrams;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal caloriesPer100g;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal proteinPer100g;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal carbohydratesPer100g;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fatPer100g;

    protected SavedMealItem() {
    }

    public SavedMealItem(Food food, BigDecimal quantityGrams) {
        this.food = food;
        this.foodName = food.getName();
        this.quantityGrams = quantityGrams;
        this.caloriesPer100g = food.getCalories();
        this.proteinPer100g = food.getProtein();
        this.carbohydratesPer100g = food.getCarbohydrates();
        this.fatPer100g = food.getFat();
    }

    public void setSavedMeal(SavedMeal savedMeal) {
        this.savedMeal = savedMeal;
    }

    public Long getId() {
        return id;
    }

    public Food getFood() {
        return food;
    }

    public String getFoodName() {
        return foodName;
    }

    public BigDecimal getQuantityGrams() {
        return quantityGrams;
    }

    public BigDecimal getCaloriesPer100g() {
        return caloriesPer100g;
    }

    public BigDecimal getProteinPer100g() {
        return proteinPer100g;
    }

    public BigDecimal getCarbohydratesPer100g() {
        return carbohydratesPer100g;
    }

    public BigDecimal getFatPer100g() {
        return fatPer100g;
    }
}
