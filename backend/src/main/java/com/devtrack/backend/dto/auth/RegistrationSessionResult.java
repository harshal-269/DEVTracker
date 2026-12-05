
package com.devtrack.backend.dto.auth;

public record RegistrationSessionResult(

        AuthResponse authResponse,

        String refreshToken

) {
}
