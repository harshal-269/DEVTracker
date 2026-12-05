
package com.devtrack.backend.service;

import com.devtrack.backend.dto.UserResponse;

import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoogleSessionService {

    private final GoogleAuthService googleAuthService;
    private final RefreshTokenService refreshTokenService;

    public GoogleSessionService(
            GoogleAuthService googleAuthService,
            RefreshTokenService refreshTokenService
    ) {

        this.googleAuthService = googleAuthService;
        this.refreshTokenService = refreshTokenService;
    }

    // ==============================
    // CREATE GOOGLE LOGIN SESSION
    // ==============================

    @Transactional
    public String createGoogleSession(OidcUser oidcUser) {

        UserResponse user =
                googleAuthService.authenticateGoogleUser(
                        oidcUser
                );

        return refreshTokenService.createRefreshToken(
                user.id()
        );
    }
}
