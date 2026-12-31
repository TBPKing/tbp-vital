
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

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(
            @Valid @RequestBody RegisterRequest request
    ) {
        return userService.register(request);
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
