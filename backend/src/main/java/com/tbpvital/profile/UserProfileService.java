package com.tbpvital.profile;

import com.tbpvital.profile.dto.ProfileResponse;
import com.tbpvital.profile.dto.SaveProfileRequest;
import com.tbpvital.user.UserAccount;
import com.tbpvital.user.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserProfileService {

    private final UserProfileRepository profileRepository;
    private final UserRepository userRepository;

    public UserProfileService(
            UserProfileRepository profileRepository,
            UserRepository userRepository
    ) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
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

        UserProfile profile = profileRepository
                .findByUser_Id(userId)
                .orElse(null);

        if (profile == null) {
            profile = new UserProfile(
                    user,
                    request.birthDate(),
                    request.sex(),
                    request.heightCm(),
                    request.weightKg(),
                    request.activityLevel(),
                    request.fitnessGoal()
            );
        } else {
            profile.update(
                    request.birthDate(),
                    request.sex(),
                    request.heightCm(),
                    request.weightKg(),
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
