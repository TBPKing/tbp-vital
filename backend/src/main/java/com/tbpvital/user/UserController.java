package com.tbpvital.user;

import com.tbpvital.user.dto.DeleteAccountRequest;
import com.tbpvital.user.dto.ProfilePhotoData;
import com.tbpvital.user.dto.UpdateDisplayNameRequest;
import com.tbpvital.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return userService.getUserById(currentUserId(jwt));
    }

    @GetMapping("/me/username-availability")
    public Map<String, Boolean> checkUsernameAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String username
    ) {
        return Map.of("available", userService.isDisplayNameAvailable(
                username, currentUserId(jwt)
        ));
    }

    @PutMapping("/me")
    public UserResponse updateCurrentUser(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateDisplayNameRequest request
    ) {
        return userService.updateDisplayName(currentUserId(jwt), request.displayName());
    }

    @PostMapping(value = "/me/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void uploadProfilePhoto(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file
    ) {
        userService.saveProfilePhoto(currentUserId(jwt), file);
    }

    @GetMapping("/me/photo")
    public ResponseEntity<byte[]> getProfilePhoto(@AuthenticationPrincipal Jwt jwt) {
        ProfilePhotoData photo = userService.getProfilePhoto(currentUserId(jwt));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.noCache())
                .body(photo.data());
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCurrentUser(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DeleteAccountRequest request
    ) {
        userService.deleteAccount(currentUserId(jwt), request);
    }

    @DeleteMapping("/me/photo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProfilePhoto(@AuthenticationPrincipal Jwt jwt) {
        userService.deleteProfilePhoto(currentUserId(jwt));
    }

    private Long currentUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
