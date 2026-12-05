
package com.devtrack.backend.dto.auth;

public record TokenResponse(

        String accessToken,
        String tokenType,
        long expiresIn

) {
}
