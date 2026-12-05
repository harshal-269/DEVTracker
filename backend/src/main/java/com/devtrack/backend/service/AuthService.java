
package com.devtrack.backend.service;

import com.devtrack.backend.dto.UserResponse;
import com.devtrack.backend.dto.auth.AuthResponse;
import com.devtrack.backend.dto.auth.LoginRequest;
import com.devtrack.backend.dto.auth.RegisterRequest;
import com.devtrack.backend.entity.User;
import com.devtrack.backend.entity.UserProfile;
import com.devtrack.backend.enums.AuthProvider;
import com.devtrack.backend.enums.UserRole;
import com.devtrack.backend.exception.BadRequestException;
import com.devtrack.backend.exception.ConflictException;
import com.devtrack.backend.exception.ResourceNotFoundException;
import com.devtrack.backend.exception.UnauthorizedException;
import com.devtrack.backend.repository.UserProfileRepository;
import com.devtrack.backend.repository.UserRepository;
import com.devtrack.backend.util.UserMapper;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // ==============================
    // USER REGISTRATION
    // ==============================

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        String displayName = request.displayName().strip();

        if (displayName.length() < 2 ||
                displayName.length() > 100) {
            throw new BadRequestException(
                    "Display name must be 2-100 characters"
            );
        }

        validatePassword(request.password());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException(
                    "Unable to register with this email"
            );
        }

        User user = new User();

        user.setEmail(email);

        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        user.setRole(UserRole.USER);
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setEnabled(true);
        user.setEmailVerified(false);

        User savedUser = userRepository.saveAndFlush(user);

        UserProfile profile = new UserProfile();

        profile.setUser(savedUser);
        profile.setDisplayName(displayName);
        profile.setTimezone("UTC");
        profile.setOnboardingCompleted(false);

        UserProfile savedProfile =
                userProfileRepository.saveAndFlush(profile);

        return buildAuthResponse(savedUser, savedProfile);
    }

    // ==============================
    // USER LOGIN
    // ==============================

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        if (request.password() == null ||
                request.password()
                        .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new UnauthorizedException(
                    "Invalid email or password"
            );
        }

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "Invalid email or password"
                        )
                );

        if (!user.isEnabled()
                || user.getAuthProvider() != AuthProvider.LOCAL
                || user.getPasswordHash() == null) {

            throw new UnauthorizedException(
                    "Invalid email or password"
            );
        }

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {

            throw new UnauthorizedException(
                    "Invalid email or password"
            );
        }

        UserProfile profile = userProfileRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User profile not found"
                        )
                );

        return buildAuthResponse(user, profile);
    }

    // ==============================
    // CURRENT USER
    // ==============================

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "Invalid user session"
                        )
                );

        if (!user.isEnabled()) {
            throw new UnauthorizedException(
                    "Invalid user session"
            );
        }

        UserProfile profile = userProfileRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User profile not found"
                        )
                );

        return UserMapper.toResponse(user, profile);
    }

    // ==============================
    // AUTH RESPONSE
    // ==============================

    private AuthResponse buildAuthResponse(
            User user,
            UserProfile profile
    ) {

        String accessToken =
                jwtService.generateAccessToken(user);

        return new AuthResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpiration() / 1000,
                UserMapper.toResponse(user, profile)
        );
    }

    // ==============================
    // EMAIL NORMALIZATION
    // ==============================

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new BadRequestException(
                    "Email is required"
            );
        }

        return email.strip().toLowerCase(Locale.ROOT);
    }

    // ==============================
    // PASSWORD VALIDATION
    // ==============================

    private void validatePassword(String password) {

        if (password == null
                || password.isBlank()
                || password.length() < 8) {

            throw new BadRequestException(
                    "Password must contain at least 8 characters"
            );
        }

        if (password.getBytes(
                StandardCharsets.UTF_8
        ).length > 72) {

            throw new BadRequestException(
                    "Password exceeds the maximum supported length"
            );
        }
    }
}
