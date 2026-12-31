package com.tbpvital.user.dto;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String email,
        String displayName,
        boolean hasProfilePhoto,
        LocalDateTime createdAt
) {
}
