
package com.devtrack.backend.util;

import com.devtrack.backend.dto.UserResponse;
import com.devtrack.backend.entity.User;
import com.devtrack.backend.entity.UserProfile;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(
            User user,
            UserProfile profile
    ) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                profile.getDisplayName(),
                profile.getAvatarUrl(),
                user.getRole(),
                user.getAuthProvider(),
                user.isEmailVerified(),
                profile.isOnboardingCompleted(),
                user.getCreatedAt()
        );
    }
}
