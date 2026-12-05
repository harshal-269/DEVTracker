
package com.devtrack.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyEmailRequest(

        @NotBlank(message = "Challenge ID is required")
        @Pattern(
                regexp = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{12}",
                message = "Invalid challenge ID"
        )
        String challengeId,

        @NotBlank(message = "Verification code is required")
        @Pattern(
                regexp = "[0-9]{6}",
                message = "Verification code must contain 6 digits"
        )
        String otp

) {
}
