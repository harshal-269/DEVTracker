
package com.devtrack.backend.dto.auth;

import com.devtrack.backend.dto.UserResponse;

public record AuthResponse(

        String accessToken,
        String tokenType,
        long expiresIn,
        UserResponse user

) {
}
