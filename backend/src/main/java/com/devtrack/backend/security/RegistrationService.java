
package com.devtrack.backend.service;

import com.devtrack.backend.config.OtpProperties;

import com.devtrack.backend.dto.auth.AuthResponse;
import com.devtrack.backend.dto.auth.RegisterRequest;
import com.devtrack.backend.dto.auth.RegistrationChallengeResponse;
import com.devtrack.backend.dto.auth.RegistrationSessionResult;
import com.devtrack.backend.dto.auth.VerifyEmailRequest;
import com.devtrack.backend.dto.auth.ResendOtpRequest;

import com.devtrack.backend.entity.PendingRegistration;
import com.devtrack.backend.entity.User;
import com.devtrack.backend.entity.UserProfile;

import com.devtrack.backend.enums.AuthProvider;
import com.devtrack.backend.enums.UserRole;

import com.devtrack.backend.exception.BadRequestException;
import com.devtrack.backend.exception.ConflictException;
import com.devtrack.backend.exception.OtpVerificationException;

import com.devtrack.backend.repository.PendingRegistrationRepository;
import com.devtrack.backend.repository.UserRepository;
import com.devtrack.backend.repository.UserProfileRepository;

import com.devtrack.backend.util.UserMapper;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class RegistrationService {

    private final PendingRegistrationRepository pendingRepository;

    private final UserRepository userRepository;

    private final UserProfileRepository profileRepository;

    private final PasswordEncoder passwordEncoder;

    private final OtpService otpService;

    private final OtpProperties otpProperties;

    private final EmailService emailService;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    public RegistrationService(
            PendingRegistrationRepository pendingRepository,
            UserRepository userRepository,
            UserProfileRepository profileRepository,
            PasswordEncoder passwordEncoder,
            OtpService otpService,
            OtpProperties otpProperties,
            EmailService emailService,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {

        this.pendingRepository = pendingRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.otpProperties = otpProperties;
        this.emailService = emailService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    // ==========================================
    // START REGISTRATION
    // ==========================================

    @Transactional
    public RegistrationChallengeResponse initiateRegistration(
            RegisterRequest request
    ) {

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        String displayName = request.displayName().strip();

        validateRegistrationDetails(
                email,
                displayName,
                request.password()
        );

        if (userRepository.existsByEmailIgnoreCase(email)) {

            throw new ConflictException(
                    "Unable to register with this email"
            );
        }

        PendingRegistration pending =
                pendingRepository.findByEmailForUpdate(email)
                        .orElse(null);

        LocalDateTime now = otpService.currentTime();

        if (pending != null) {

            if (!otpService.isExpired(
                    pending.getRegistrationExpiresAt()
            )) {

                // DEVTracker 2.3.4 secure resume
                if (!passwordEncoder.matches(request.password(), pending.getPasswordHash())) {
                    throw new ConflictException("A registration is pending. Use the original password or try again after expiration.");
                }
                if (!otpService.hasAttemptsRemaining(pending.getFailedAttempts())) {
                    throw new BadRequestException("Verification attempt limit reached. Try again after registration expires.");
                }
                return buildChallengeResponse(pending);
            }

        } else {

            pending = new PendingRegistration();
        }

        String challengeId =
                otpService.generateChallengeId();

        String otp = otpService.generateOtp();

        pending.setChallengeId(challengeId);

        pending.setEmail(email);

        pending.setDisplayName(displayName);

        pending.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        pending.setOtpHash(
                otpService.hashOtp(
                        challengeId,
                        email,
                        otp
                )
        );

        pending.setOtpExpiresAt(
                now.plusMinutes(
                        otpProperties.getExpirationMinutes()
                )
        );

        pending.setRegistrationExpiresAt(
                now.plusMinutes(
                        otpProperties.getRegistrationExpirationMinutes()
                )
        );

        pending.setFailedAttempts(0);

        pending.setResendCount(0);

        pending.setLastOtpSentAt(now);

        pendingRepository.saveAndFlush(pending);

        emailService.sendVerificationEmail(
                email,
                displayName,
                otp
        );

        return buildChallengeResponse(pending);
    }

    // ==========================================
    // VERIFY EMAIL AND CREATE ACCOUNT
    // ==========================================

    @Transactional(
            noRollbackFor = OtpVerificationException.class
    )
    public RegistrationSessionResult verifyEmail(
            VerifyEmailRequest request
    ) {

        PendingRegistration pending =
                findLockedRegistration(
                        request.challengeId()
                );

        validateActiveRegistration(pending);

        if (otpService.isExpired(
                pending.getOtpExpiresAt()
        )) {

            throw new OtpVerificationException(
                    "Verification code has expired. "
                            + "Request a new code."
            );
        }

        if (!otpService.hasAttemptsRemaining(
                pending.getFailedAttempts()
        )) {

            throw new OtpVerificationException(
                    "Maximum verification attempts reached. "
                            + "Wait until the registration expires."
            );
        }

        boolean validOtp = otpService.verifyOtp(
                pending.getChallengeId(),
                pending.getEmail(),
                request.otp(),
                pending.getOtpHash()
        );

        if (!validOtp) {

            int failedAttempts =
                    pending.getFailedAttempts() + 1;

            pending.setFailedAttempts(failedAttempts);

            pendingRepository.saveAndFlush(pending);

            int remainingAttempts = Math.max(
                    0,
                    otpProperties.getMaxAttempts()
                            - failedAttempts
            );

            throw new OtpVerificationException(
                    "Invalid verification code. "
                            + remainingAttempts
                            + " attempts remaining."
            );
        }

        if (userRepository.existsByEmailIgnoreCase(
                pending.getEmail()
        )) {

            throw new ConflictException(
                    "Unable to register with this email"
            );
        }

        // Create verified user

        User user = new User();

        user.setEmail(pending.getEmail());

        user.setPasswordHash(
                pending.getPasswordHash()
        );

        user.setRole(UserRole.USER);

        user.setAuthProvider(AuthProvider.LOCAL);

        user.setEnabled(true);

        user.setEmailVerified(true);

        user = userRepository.saveAndFlush(user);

        // Create user profile

        UserProfile profile = new UserProfile();

        profile.setUser(user);

        profile.setDisplayName(
                pending.getDisplayName()
        );

        profile.setTimezone("UTC");

        profile.setOnboardingCompleted(false);

        profile = profileRepository.saveAndFlush(profile);

        // Generate access token

        String accessToken =
                jwtService.generateAccessToken(user);

        // Generate refresh session

        String refreshToken =
                refreshTokenService.createRefreshToken(
                        user.getId()
                );

        AuthResponse authResponse =
                new AuthResponse(
                        accessToken,
                        "Bearer",
                        jwtService.getAccessTokenExpiration()
                                / 1000,
                        UserMapper.toResponse(user, profile)
                );

        // Consume registration challenge

        pendingRepository.delete(pending);

        pendingRepository.flush();

        return new RegistrationSessionResult(
                authResponse,
                refreshToken
        );
    }

    // ==========================================
    // RESEND VERIFICATION CODE
    // ==========================================

    @Transactional
    public RegistrationChallengeResponse resendOtp(
            ResendOtpRequest request
    ) {

        PendingRegistration pending =
                findLockedRegistration(
                        request.challengeId()
                );

        validateActiveRegistration(pending);

        if (!otpService.hasAttemptsRemaining(
                pending.getFailedAttempts()
        )) {

            throw new BadRequestException(
                    "Maximum verification attempts reached."
            );
        }

        if (!otpService.canResend(
                pending.getLastOtpSentAt()
        )) {

            throw new BadRequestException(
                    "Please wait before requesting "
                            + "another verification code."
            );
        }

        if (!otpService.hasResendsRemaining(
                pending.getResendCount()
        )) {

            throw new BadRequestException(
                    "Maximum OTP resend limit reached."
            );
        }

        if (userRepository.existsByEmailIgnoreCase(
                pending.getEmail()
        )) {

            throw new ConflictException(
                    "Unable to continue registration"
            );
        }

        String otp;

        String newOtpHash;

        // Ensure the previous code is not reused.

        do {

            otp = otpService.generateOtp();

            newOtpHash = otpService.hashOtp(
                    pending.getChallengeId(),
                    pending.getEmail(),
                    otp
            );

        } while (
                newOtpHash.equals(pending.getOtpHash())
        );

        LocalDateTime now = otpService.currentTime();

        LocalDateTime otpExpiration =
                now.plusMinutes(
                        otpProperties.getExpirationMinutes()
                );

        if (otpExpiration.isAfter(
                pending.getRegistrationExpiresAt()
        )) {

            throw new BadRequestException(
                    "Registration is about to expire. "
                            + "Please start again after expiration."
            );
        }

        pending.setOtpHash(newOtpHash);

        pending.setOtpExpiresAt(otpExpiration);

        pending.setLastOtpSentAt(now);

        pending.setResendCount(
                pending.getResendCount() + 1
        );

        // Do not reset failed attempts on resend.

        pendingRepository.saveAndFlush(pending);

        emailService.sendVerificationEmail(
                pending.getEmail(),
                pending.getDisplayName(),
                otp
        );

        return buildChallengeResponse(pending);
    }

    // ==========================================
    // FIND AND LOCK REGISTRATION
    // ==========================================

    private PendingRegistration findLockedRegistration(
            String challengeId
    ) {

        return pendingRepository
                .findByChallengeIdForUpdate(challengeId)
                .orElseThrow(
                        () -> new OtpVerificationException(
                                "Invalid or expired registration."
                        )
                );
    }

    // ==========================================
    // VALIDATE REGISTRATION EXPIRATION
    // ==========================================

    private void validateActiveRegistration(
            PendingRegistration pending
    ) {

        if (otpService.isExpired(
                pending.getRegistrationExpiresAt()
        )) {

            throw new OtpVerificationException(
                    "Registration has expired. "
                            + "Please register again."
            );
        }
    }

    // ==========================================
    // VALIDATE REGISTRATION DETAILS
    // ==========================================

    private void validateRegistrationDetails(
            String email,
            String displayName,
            String password
    ) {

        if (email.isBlank() || email.length() > 254) {

            throw new BadRequestException(
                    "Invalid email address"
            );
        }

        if (displayName.length() < 2
                || displayName.length() > 100) {

            throw new BadRequestException(
                    "Display name must contain "
                            + "between 2 and 100 characters"
            );
        }

        if (password == null
                || password.length() < 8
                || password.getBytes(
                StandardCharsets.UTF_8
        ).length > 72) {

            throw new BadRequestException(
                    "Password must contain at least "
                            + "8 characters and at most 72 bytes"
            );
        }
    }

    // ==========================================
    // BUILD SAFE CHALLENGE RESPONSE
    // ==========================================

    private RegistrationChallengeResponse
    buildChallengeResponse(
            PendingRegistration pending
    ) {

        LocalDateTime now = otpService.currentTime();

        long expiresIn = Math.max(
                0,
                Duration.between(
                        now,
                        pending.getOtpExpiresAt()
                ).toSeconds()
        );

        long resendAfter = Math.max(
                0,
                Duration.between(
                        now,
                        pending.getLastOtpSentAt()
                                .plusSeconds(
                                        otpProperties
                                                .getResendCooldownSeconds()
                                )
                ).toSeconds()
        );

        int remainingResends = Math.max(
                0,
                otpProperties.getMaxResends()
                        - pending.getResendCount()
        );

        return new RegistrationChallengeResponse(
                pending.getChallengeId(),
                pending.getEmail(),
                expiresIn,
                resendAfter,
                remainingResends
        );
    }
}
