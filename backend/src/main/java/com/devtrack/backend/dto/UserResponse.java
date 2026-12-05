
package com.devtrack.backend.dto;

import com.devtrack.backend.enums.AuthProvider;
import com.devtrack.backend.enums.UserRole;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String email,
        String displayName,
        String avatarUrl,
        UserRole role,
        AuthProvider authProvider,
        boolean emailVerified,
        boolean onboardingCompleted,
        LocalDateTime createdAt
) {
}
