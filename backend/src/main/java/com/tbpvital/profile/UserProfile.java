package com.tbpvital.profile;

import com.tbpvital.user.UserAccount;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserAccount user;

    @Column(nullable = false)
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sex sex;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal heightCm;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActivityLevel activityLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FitnessGoal fitnessGoal;

    protected UserProfile() {
    }

    public UserProfile(
            UserAccount user,
            LocalDate birthDate,
            Sex sex,
            BigDecimal heightCm,
            BigDecimal weightKg,
            ActivityLevel activityLevel,
            FitnessGoal fitnessGoal
    ) {
        this.user = user;
        update(
                birthDate,
                sex,
                heightCm,
                weightKg,
                activityLevel,
                fitnessGoal
        );
    }

    public void update(
            LocalDate birthDate,
            Sex sex,
            BigDecimal heightCm,
            BigDecimal weightKg,
            ActivityLevel activityLevel,
            FitnessGoal fitnessGoal
    ) {
        this.birthDate = birthDate;
        this.sex = sex;
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.activityLevel = activityLevel;
        this.fitnessGoal = fitnessGoal;
    }

    public void updateWeight(BigDecimal weightKg) {
        this.weightKg = weightKg;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getUser() {
        return user;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public Sex getSex() {
        return sex;
    }

    public BigDecimal getHeightCm() {
        return heightCm;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public ActivityLevel getActivityLevel() {
        return activityLevel;
    }

    public FitnessGoal getFitnessGoal() {
        return fitnessGoal;
    }
}
