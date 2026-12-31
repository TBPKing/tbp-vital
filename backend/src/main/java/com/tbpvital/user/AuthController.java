
package com.tbpvital.user;

import com.tbpvital.user.dto.AuthResponse;
import com.tbpvital.user.dto.LoginRequest;
import com.tbpvital.user.dto.RegisterRequest;
import com.tbpvital.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final EmailVerificationService emailVerificationService;

    public AuthController(UserService userService, EmailVerificationService emailVerificationService) {
        this.userService = userService;
        this.emailVerificationService = emailVerificationService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(
            @Valid @RequestBody RegisterRequest request
    ) {
        return userService.register(request);
    }

    @GetMapping("/verify-email")
    public org.springframework.http.ResponseEntity<String> verifyEmail(@RequestParam String token) {
        emailVerificationService.verify(token);
        return org.springframework.http.ResponseEntity.ok()
                .contentType(new org.springframework.http.MediaType("text", "html", java.nio.charset.StandardCharsets.UTF_8))
                .body("<!DOCTYPE html><html lang='ro'><head><meta charset='UTF-8'></head>"
                        + "<body style='font-family:Arial;text-align:center;padding:48px'>"
                        + "<h2>Adresa de email a fost confirmată!</h2>"
                        + "<p>Te poți întoarce în aplicația TBP Vital și te poți autentifica.</p>"
                        + "</body></html>");
    }

    @PostMapping("/resend-verification")
    public Map<String, String> resendVerification(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", "");
        emailVerificationService.resend(email);
        return Map.of("message", "Dacă există un cont neconfirmat pentru această adresă, am trimis un nou link.");
    }

    @GetMapping("/username-availability")
    public Map<String, Boolean> checkUsernameAvailability(
            @RequestParam String username
    ) {
        return Map.of("available", userService.isDisplayNameAvailable(username, null));
    }

    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request
    ) {
        return userService.login(request);
    }
}
