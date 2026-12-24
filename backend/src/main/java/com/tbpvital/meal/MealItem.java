package com.tbpvital.meal;

import com.tbpvital.food.Food;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "meal_items")
public class MealItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meal_id", nullable = false)
    private Meal meal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_id", nullable = false)
    private Food food;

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

    protected MealItem() {
    }

    public MealItem(
            Food food,
            BigDecimal quantityGrams,
            BigDecimal caloriesPer100g,
            BigDecimal proteinPer100g,
            BigDecimal carbohydratesPer100g,
            BigDecimal fatPer100g
    ) {
        this.food = food;
        this.quantityGrams = quantityGrams;
        this.caloriesPer100g = caloriesPer100g;
        this.proteinPer100g = proteinPer100g;
        this.carbohydratesPer100g = carbohydratesPer100g;
        this.fatPer100g = fatPer100g;
    }

    public void setMeal(Meal meal) {
        this.meal = meal;
    }

    public Long getId() {
        return id;
    }

    public Meal getMeal() {
        return meal;
    }

    public Food getFood() {
        return food;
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
