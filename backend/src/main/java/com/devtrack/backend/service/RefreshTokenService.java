
package com.devtrack.backend.service;

import com.devtrack.backend.config.JwtProperties;
import com.devtrack.backend.dto.auth.RefreshTokenResult;
import com.devtrack.backend.dto.auth.TokenResponse;
import com.devtrack.backend.entity.RefreshToken;
import com.devtrack.backend.entity.User;
import com.devtrack.backend.exception.UnauthorizedException;
import com.devtrack.backend.repository.RefreshTokenRepository;
import com.devtrack.backend.repository.UserRepository;
import com.devtrack.backend.util.TokenUtils;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtProperties jwtProperties;
    private final JwtService jwtService;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            JwtProperties jwtProperties,
            JwtService jwtService
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtProperties = jwtProperties;
        this.jwtService = jwtService;
    }

    // ==============================
    // CREATE REFRESH TOKEN
    // ==============================

    @Transactional
    public String createRefreshToken(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(this::invalidSession);

        if (!user.isEnabled() || !user.isEmailVerified()) {
            throw invalidSession();
        }

        return generateAndSaveToken(user);
    }

    // ==============================
    // ROTATE REFRESH TOKEN
    // ==============================

    @Transactional
    public RefreshTokenResult rotateRefreshToken(
            String rawToken
    ) {

        validateToken(rawToken);

        String tokenHash = TokenUtils.hashToken(rawToken);

        RefreshToken existingToken =
                refreshTokenRepository
                        .findByTokenHash(tokenHash)
                        .orElseThrow(this::invalidSession);

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        if (existingToken.isRevoked()
                || !existingToken.getExpiresAt().isAfter(now)) {

            throw invalidSession();
        }

        User user = existingToken.getUser();

        if (!user.isEnabled() || !user.isEmailVerified()) {
            throw invalidSession();
        }

        // Only one concurrent request can consume this token.

        int updated = refreshTokenRepository
                .revokeActiveToken(tokenHash, now);

        if (updated != 1) {
            throw invalidSession();
        }

        String newRefreshToken = generateAndSaveToken(user);

        String newAccessToken =
                jwtService.generateAccessToken(user);

        TokenResponse tokenResponse = new TokenResponse(
                newAccessToken,
                "Bearer",
                jwtService.getAccessTokenExpiration() / 1000
        );

        return new RefreshTokenResult(
                tokenResponse,
                newRefreshToken
        );
    }

    // ==============================
    // LOGOUT CURRENT SESSION
    // ==============================

    @Transactional
    public void revokeRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        if (rawToken.length() != 43
                || !rawToken.matches("[A-Za-z0-9_-]+")) {
            return;
        }

        String tokenHash = TokenUtils.hashToken(rawToken);

        refreshTokenRepository.revokeByTokenHash(tokenHash);
    }

    // ==============================
    // LOGOUT ALL SESSIONS
    // ==============================

    @Transactional
    public void revokeAllUserTokens(Long userId) {

        refreshTokenRepository.revokeAllByUserId(userId);
    }

    // ==============================
    // REMOVE EXPIRED TOKENS
    // ==============================

    @Transactional
    public long deleteExpiredTokens() {

        return refreshTokenRepository.deleteByExpiresAtBefore(
                LocalDateTime.now(ZoneOffset.UTC)
        );
    }

    // ==============================
    // INTERNAL TOKEN GENERATION
    // ==============================

    private String generateAndSaveToken(User user) {

        String rawToken = TokenUtils.generateRefreshToken();

        String tokenHash = TokenUtils.hashToken(rawToken);

        LocalDateTime expiresAt =
                LocalDateTime.now(ZoneOffset.UTC)
                        .plus(
                                java.time.Duration.ofMillis(
                                        jwtProperties
                                                .getRefreshTokenExpiration()
                                )
                        );

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setUser(user);
        refreshToken.setTokenHash(tokenHash);
        refreshToken.setExpiresAt(expiresAt);
        refreshToken.setRevoked(false);

        refreshTokenRepository.saveAndFlush(refreshToken);

        return rawToken;
    }

    // ==============================
    // TOKEN VALIDATION
    // ==============================

    private void validateToken(String rawToken) {

        if (rawToken == null
                || rawToken.length() != 43
                || !rawToken.matches("[A-Za-z0-9_-]+")) {

            throw invalidSession();
        }
    }

    private UnauthorizedException invalidSession() {

        return new UnauthorizedException(
                "Invalid or expired session. Please log in again."
        );
    }
}
