package com.tbpvital.profile;

import com.tbpvital.profile.dto.ProfileResponse;
import com.tbpvital.profile.dto.SaveProfileRequest;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me/profile")
public class UserProfileController {

    private final UserProfileService profileService;

    public UserProfileController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileResponse getProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return profileService.getProfile(userId);
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public ProfileResponse saveProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SaveProfileRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        return profileService.saveProfile(userId, request);
    }
}
