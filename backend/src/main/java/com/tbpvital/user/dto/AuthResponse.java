package com.tbpvital.user.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Long userId,
        String email,
        String displayName
) {
}
