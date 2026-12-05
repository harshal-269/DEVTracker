
package com.devtrack.backend.service;

import com.devtrack.backend.dto.UserResponse;
import com.devtrack.backend.dto.auth.AuthResponse;
import com.devtrack.backend.dto.auth.LoginRequest;

import com.devtrack.backend.entity.User;
import com.devtrack.backend.entity.UserProfile;

import com.devtrack.backend.enums.AuthProvider;

import com.devtrack.backend.exception.ResourceNotFoundException;
import com.devtrack.backend.exception.UnauthorizedException;

import com.devtrack.backend.repository.UserRepository;
import com.devtrack.backend.repository.UserProfileRepository;

import com.devtrack.backend.util.UserMapper;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            UserProfileRepository profileRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // ==========================================
    // LOGIN VERIFIED ACCOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        String password = request.password();

        if (password == null
                || password.getBytes(
                StandardCharsets.UTF_8
        ).length > 72) {

            throw invalidCredentials();
        }

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(this::invalidCredentials);

        if (!user.isEnabled()
                || user.getAuthProvider() != AuthProvider.LOCAL
                || user.getPasswordHash() == null) {

            throw invalidCredentials();
        }

        if (!passwordEncoder.matches(
                password,
                user.getPasswordHash()
        )) {
            throw invalidCredentials();
        }

        if (!user.isEmailVerified()) {

            throw new UnauthorizedException(
                    "Please verify your email address before logging in."
            );
        }

        UserProfile profile = profileRepository
                .findByUserId(user.getId())
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "User profile not found"
                        )
                );

        String accessToken =
                jwtService.generateAccessToken(user);

        return new AuthResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpiration() / 1000,
                UserMapper.toResponse(user, profile)
        );
    }

    // ==========================================
    // GET CURRENT USER
    // ==========================================

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {

        User user = userRepository
                .findById(userId)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "User not found"
                        )
                );

        if (!user.isEnabled() || !user.isEmailVerified()) {

            throw new UnauthorizedException(
                    "Account is unavailable or unverified"
            );
        }

        UserProfile profile = profileRepository
                .findByUserId(userId)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "User profile not found"
                        )
                );

        return UserMapper.toResponse(user, profile);
    }

    // ==========================================
    // INVALID CREDENTIALS
    // ==========================================

    private UnauthorizedException invalidCredentials() {

        return new UnauthorizedException(
                "Invalid email or password"
        );
    }
}
