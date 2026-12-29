
package com.tbpvital.nutrition;

import com.tbpvital.nutrition.dto.NutritionGoalResponse;
import com.tbpvital.nutrition.dto.UpdateNutritionGoalRequest;
import com.tbpvital.profile.*;
import com.tbpvital.user.UserAccount;
import com.tbpvital.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;

@Service
@Transactional
public class NutritionGoalService {

    private static final BigDecimal FOUR = new BigDecimal("4");
    private static final BigDecimal NINE = new BigDecimal("9");

    private final NutritionGoalRepository goalRepository;
    private final NutritionGoalHistoryRepository historyRepository;
    private final UserProfileRepository profileRepository;
    private final UserRepository userRepository;

    public NutritionGoalService(
            NutritionGoalRepository goalRepository,
            NutritionGoalHistoryRepository historyRepository,
            UserProfileRepository profileRepository,
            UserRepository userRepository
    ) {
        this.goalRepository = goalRepository;
        this.historyRepository = historyRepository;
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
    }

    public NutritionGoalResponse getGoals(Long userId) {

        NutritionGoal goal = goalRepository.findByUser_Id(userId)
                .orElseGet(() -> calculateAndSave(userId));

        return toResponse(goal);
    }

public NutritionGoalResponse calculateGoals(Long userId) {

    NutritionGoal goal = goalRepository.findByUser_Id(userId)
            .orElse(null);

    if (goal == null || goal.getSource() == GoalSource.AUTOMATIC) {
        goal = calculateAndSave(userId);
    }

    return toResponse(goal);
}
    public NutritionGoalResponse updateGoals(
            Long userId,
            UpdateNutritionGoalRequest request
    ) {
        NutritionGoal goal = goalRepository.findByUser_Id(userId)
                .orElseGet(() -> calculateAndSave(userId));

        goal.update(
                request.targetCalories(),
                request.targetProtein(),
                request.targetCarbohydrates(),
                request.targetFat(),
                GoalSource.MANUAL
        );

        goal = goalRepository.save(goal);
        saveHistory(goal);

        return toResponse(goal);
    }

    public NutritionGoalResponse resetGoalsToAutomatic(Long userId) {

        NutritionGoal goal = calculateAndSave(userId);

        return toResponse(goal);
    }

    private NutritionGoal calculateAndSave(Long userId) {

        UserProfile profile = profileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Trebuie sa completezi profilul inainte de calcul"
                ));

        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizatorul nu a fost gasit"
                ));

        int age = Period.between(
                profile.getBirthDate(),
                LocalDate.now()
        ).getYears();

        if (age <= 0 || age > 120) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Data nasterii nu este valida"
            );
        }

        BigDecimal weight = profile.getWeightKg();
        BigDecimal height = profile.getHeightCm();

        // Formula Mifflin-St Jeor.
        BigDecimal bmr = weight.multiply(new BigDecimal("10"))
                .add(height.multiply(new BigDecimal("6.25")))
                .subtract(new BigDecimal(age).multiply(new BigDecimal("5")));

        if (profile.getSex() == Sex.MALE) {
            bmr = bmr.add(new BigDecimal("5"));
        } else {
            bmr = bmr.subtract(new BigDecimal("161"));
        }

        // Aplicam factorul nivelului de activitate.
        BigDecimal activityFactor = getActivityFactor(
                profile.getActivityLevel()
        );

        BigDecimal tdee = bmr.multiply(activityFactor);

        // Ajustam caloriile in functie de obiectiv.
        BigDecimal calorieMultiplier = switch (profile.getFitnessGoal()) {
            case LOSE_WEIGHT -> new BigDecimal("0.85");
            case MAINTAIN_WEIGHT -> BigDecimal.ONE;
            case GAIN_MUSCLE -> new BigDecimal("1.10");
        };

        BigDecimal targetCalories = tdee
                .multiply(calorieMultiplier)
                .setScale(0, RoundingMode.HALF_UP);

        // Stabilim proteinele in functie de obiectiv.
        BigDecimal proteinFactor = switch (profile.getFitnessGoal()) {
            case LOSE_WEIGHT -> new BigDecimal("2.0");
            case MAINTAIN_WEIGHT -> new BigDecimal("1.6");
            case GAIN_MUSCLE -> new BigDecimal("1.8");
        };

        BigDecimal targetProtein = weight
                .multiply(proteinFactor)
                .setScale(2, RoundingMode.HALF_UP);

        // Stabilim grasimile la 0.8 g/kg.
        BigDecimal targetFat = weight
                .multiply(new BigDecimal("0.8"))
                .setScale(2, RoundingMode.HALF_UP);

        // Caloriile ramase sunt alocate carbohidratilor.
        BigDecimal proteinCalories = targetProtein.multiply(FOUR);
        BigDecimal fatCalories = targetFat.multiply(NINE);

        BigDecimal remainingCalories = targetCalories
                .subtract(proteinCalories)
                .subtract(fatCalories);

        if (remainingCalories.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Obiectivul caloric este prea mic pentru distributia macro"
            );
        }

        BigDecimal targetCarbohydrates = remainingCalories
                .divide(FOUR, 2, RoundingMode.HALF_UP);

        NutritionGoal goal = goalRepository.findByUser_Id(userId)
                .orElse(null);

        if (goal == null) {
            goal = new NutritionGoal(
                    user,
                    targetCalories,
                    targetProtein,
                    targetCarbohydrates,
                    targetFat,
                    GoalSource.AUTOMATIC
            );
        } else {
            goal.update(
                    targetCalories,
                    targetProtein,
                    targetCarbohydrates,
                    targetFat,
                    GoalSource.AUTOMATIC
            );
        }

        goal = goalRepository.save(goal);
        saveHistory(goal);

        return goal;
    }

    private void saveHistory(NutritionGoal goal) {

        NutritionGoalHistory history = new NutritionGoalHistory(
                goal,
                goal.getUpdatedAt()
        );

        historyRepository.save(history);
    }

    private BigDecimal getActivityFactor(ActivityLevel level) {

        return switch (level) {
            case SEDENTARY -> new BigDecimal("1.20");
            case LIGHT -> new BigDecimal("1.375");
            case MODERATE -> new BigDecimal("1.55");
            case ACTIVE -> new BigDecimal("1.725");
            case VERY_ACTIVE -> new BigDecimal("1.90");
        };
    }

    private NutritionGoalResponse toResponse(NutritionGoal goal) {

        return new NutritionGoalResponse(
                goal.getId(),
                goal.getTargetCalories(),
                goal.getTargetProtein(),
                goal.getTargetCarbohydrates(),
                goal.getTargetFat(),
                goal.getSource(),
                goal.getUpdatedAt()
        );
    }
}
