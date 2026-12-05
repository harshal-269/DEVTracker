
package com.devtrack.backend.dto.auth;

public record RegistrationChallengeResponse(

        String challengeId,

        String email,

        long expiresIn,

        long resendAfter,

        int remainingResends

) {
}
