
package com.tbpvital.nutrition;

import com.tbpvital.user.UserAccount;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "nutrition_goal_history")
public class NutritionGoalHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal targetCalories;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal targetProtein;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal targetCarbohydrates;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal targetFat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GoalSource source;

    @Column(nullable = false)
    private LocalDateTime effectiveAt;

    protected NutritionGoalHistory() {
    }

    public NutritionGoalHistory(
            NutritionGoal goal,
            LocalDateTime effectiveAt
    ) {
        this.user = goal.getUser();
        this.targetCalories = goal.getTargetCalories();
        this.targetProtein = goal.getTargetProtein();
        this.targetCarbohydrates = goal.getTargetCarbohydrates();
        this.targetFat = goal.getTargetFat();
        this.source = goal.getSource();
        this.effectiveAt = effectiveAt;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getUser() {
        return user;
    }

    public BigDecimal getTargetCalories() {
        return targetCalories;
    }

    public BigDecimal getTargetProtein() {
        return targetProtein;
    }

    public BigDecimal getTargetCarbohydrates() {
        return targetCarbohydrates;
    }

    public BigDecimal getTargetFat() {
        return targetFat;
    }

    public GoalSource getSource() {
        return source;
    }

    public LocalDateTime getEffectiveAt() {
        return effectiveAt;
    }
}
