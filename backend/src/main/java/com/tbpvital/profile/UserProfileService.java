package com.tbpvital.profile;

import com.tbpvital.profile.dto.ProfileResponse;
import com.tbpvital.profile.dto.SaveProfileRequest;
import com.tbpvital.user.UserAccount;
import com.tbpvital.user.UserRepository;
import com.tbpvital.weight.WeightEntry;
import com.tbpvital.weight.WeightRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class UserProfileService {

    private final UserProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final WeightRepository weightRepository;

    public UserProfileService(
            UserProfileRepository profileRepository,
            UserRepository userRepository,
            WeightRepository weightRepository
    ) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.weightRepository = weightRepository;
    }

    public ProfileResponse getProfile(Long userId) {

        UserProfile profile = profileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Profilul nu a fost gasit"
                ));

        return toResponse(profile);
    }

    public ProfileResponse saveProfile(
            Long userId,
            SaveProfileRequest request
    ) {

        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizatorul nu a fost gasit"
                ));

        WeightEntry latestEntry = weightRepository
                .findFirstByUser_IdOrderByMeasurementDateDescIdDesc(userId)
                .orElse(null);

        var currentWeight = latestEntry != null
                ? latestEntry.getWeightKg()
                : request.weightKg();

        UserProfile profile = profileRepository
                .findByUser_Id(userId)
                .orElse(null);

        if (profile == null) {
            profile = new UserProfile(
                    user,
                    request.birthDate(),
                    request.sex(),
                    request.heightCm(),
                    currentWeight,
                    request.activityLevel(),
                    request.fitnessGoal()
            );
        } else {
            profile.update(
                    request.birthDate(),
                    request.sex(),
                    request.heightCm(),
                    currentWeight,
                    request.activityLevel(),
                    request.fitnessGoal()
            );
        }

        UserProfile saved = profileRepository.save(profile);

        return toResponse(saved);
    }

    private ProfileResponse toResponse(UserProfile profile) {
        return new ProfileResponse(
                profile.getId(),
                profile.getBirthDate(),
                profile.getSex(),
                profile.getHeightCm(),
                profile.getWeightKg(),
                profile.getActivityLevel(),
                profile.getFitnessGoal()
        );
    }
}
