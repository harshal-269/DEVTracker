
package com.devtrack.backend.service;

import com.devtrack.backend.config.OtpProperties;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class OtpService {

    private static final String HMAC_ALGORITHM =
            "HmacSHA256";

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    private final OtpProperties otpProperties;

    private final SecretKeySpec secretKey;

    public OtpService(OtpProperties otpProperties) {

        this.otpProperties = otpProperties;

        byte[] secretBytes;

        try {

            secretBytes = Base64.getDecoder()
                    .decode(otpProperties.getSecret());

        } catch (IllegalArgumentException exception) {

            throw new IllegalStateException(
                    "OTP_SECRET must be valid Base64",
                    exception
            );
        }

        if (secretBytes.length < 32) {

            throw new IllegalStateException(
                    "OTP_SECRET must contain at least 32 bytes"
            );
        }

        this.secretKey = new SecretKeySpec(
                secretBytes,
                HMAC_ALGORITHM
        );
    }

    // ==========================================
    // GENERATE REGISTRATION CHALLENGE
    // ==========================================

    public String generateChallengeId() {

        return UUID.randomUUID().toString();
    }

    // ==========================================
    // GENERATE SECURE SIX-DIGIT OTP
    // ==========================================

    public String generateOtp() {

        int number = SECURE_RANDOM.nextInt(1_000_000);

        return String.format(
                Locale.ROOT,
                "%06d",
                number
        );
    }

    // ==========================================
    // HASH OTP USING HMAC-SHA256
    // ==========================================

    public String hashOtp(
            String challengeId,
            String email,
            String otp
    ) {

        if (challengeId == null
                || challengeId.isBlank()
                || email == null
                || email.isBlank()
                || !isValidOtpFormat(otp)) {

            throw new IllegalArgumentException(
                    "Invalid OTP hashing parameters"
            );
        }

        String normalizedEmail = email.strip()
                .toLowerCase(Locale.ROOT);

        String payload =
                "devtracker:registration:v1"
                        + "\n" + challengeId
                        + "\n" + normalizedEmail
                        + "\n" + otp;

        try {

            Mac mac = Mac.getInstance(HMAC_ALGORITHM);

            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (GeneralSecurityException exception) {

            throw new IllegalStateException(
                    "Unable to securely hash OTP",
                    exception
            );
        }
    }

    // ==========================================
    // VERIFY OTP SECURELY
    // ==========================================

    public boolean verifyOtp(
            String challengeId,
            String email,
            String submittedOtp,
            String storedOtpHash
    ) {

        if (!isValidOtpFormat(submittedOtp)
                || storedOtpHash == null
                || storedOtpHash.length() != 64) {

            return false;
        }

        String submittedOtpHash = hashOtp(
                challengeId,
                email,
                submittedOtp
        );

        try {

            byte[] expectedHash =
                    HexFormat.of().parseHex(storedOtpHash);

            byte[] actualHash =
                    HexFormat.of().parseHex(submittedOtpHash);

            return MessageDigest.isEqual(
                    expectedHash,
                    actualHash
            );

        } catch (IllegalArgumentException exception) {

            return false;
        }
    }

    // ==========================================
    // VALIDATE OTP FORMAT
    // ==========================================

    public boolean isValidOtpFormat(String otp) {

        return otp != null
                && otp.matches("[0-9]{6}");
    }

    // ==========================================
    // UTC TIME
    // ==========================================

    public LocalDateTime currentTime() {

        return LocalDateTime.now(ZoneOffset.UTC);
    }

    // ==========================================
    // OTP EXPIRATION
    // ==========================================

    public LocalDateTime calculateOtpExpiration() {

        return currentTime().plusMinutes(
                otpProperties.getExpirationMinutes()
        );
    }

    // ==========================================
    // REGISTRATION EXPIRATION
    // ==========================================

    public LocalDateTime calculateRegistrationExpiration() {

        return currentTime().plusMinutes(
                otpProperties.getRegistrationExpirationMinutes()
        );
    }

    // ==========================================
    // CHECK EXPIRATION
    // ==========================================

    public boolean isExpired(LocalDateTime expiresAt) {

        return expiresAt == null
                || !expiresAt.isAfter(currentTime());
    }

    // ==========================================
    // CHECK RESEND COOLDOWN
    // ==========================================

    public boolean canResend(LocalDateTime lastOtpSentAt) {

        if (lastOtpSentAt == null) {
            return true;
        }

        LocalDateTime nextAllowedTime =
                lastOtpSentAt.plusSeconds(
                        otpProperties.getResendCooldownSeconds()
                );

        return !currentTime().isBefore(nextAllowedTime);
    }

    // ==========================================
    // CHECK VERIFICATION ATTEMPTS
    // ==========================================

    public boolean hasAttemptsRemaining(int failedAttempts) {

        return failedAttempts >= 0
                && failedAttempts < otpProperties.getMaxAttempts();
    }

    // ==========================================
    // CHECK RESEND LIMIT
    // ==========================================

    public boolean hasResendsRemaining(int resendCount) {

        return resendCount >= 0
                && resendCount < otpProperties.getMaxResends();
    }
}
