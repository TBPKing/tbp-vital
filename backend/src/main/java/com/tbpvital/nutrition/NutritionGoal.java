package com.tbpvital.nutrition;

import com.tbpvital.user.UserAccount;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "nutrition_goals")
public class NutritionGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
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
    private LocalDateTime updatedAt;

    protected NutritionGoal() {
    }

    public NutritionGoal(
            UserAccount user,
            BigDecimal targetCalories,
            BigDecimal targetProtein,
            BigDecimal targetCarbohydrates,
            BigDecimal targetFat,
            GoalSource source
    ) {
        this.user = user;
        update(
                targetCalories,
                targetProtein,
                targetCarbohydrates,
                targetFat,
                source
        );
    }

    public void update(
            BigDecimal targetCalories,
            BigDecimal targetProtein,
            BigDecimal targetCarbohydrates,
            BigDecimal targetFat,
            GoalSource source
    ) {
        this.targetCalories = targetCalories;
        this.targetProtein = targetProtein;
        this.targetCarbohydrates = targetCarbohydrates;
        this.targetFat = targetFat;
        this.source = source;
        this.updatedAt = LocalDateTime.now();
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
