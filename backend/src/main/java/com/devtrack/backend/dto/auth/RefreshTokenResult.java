
package com.devtrack.backend.dto.auth;

public record RefreshTokenResult(

        TokenResponse tokenResponse,
        String refreshToken

) {
}
