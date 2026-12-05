
package com.devtrack.backend.controller;

import com.devtrack.backend.dto.ApiResponse;
import com.devtrack.backend.dto.UserResponse;
import com.devtrack.backend.dto.auth.AuthResponse;
import com.devtrack.backend.dto.auth.LoginRequest;
import com.devtrack.backend.dto.auth.RegisterRequest;
import com.devtrack.backend.dto.auth.RefreshTokenResult;
import com.devtrack.backend.dto.auth.TokenResponse;
import com.devtrack.backend.exception.UnauthorizedException;
import com.devtrack.backend.service.AuthCookieService;
import com.devtrack.backend.service.AuthService;
import com.devtrack.backend.service.RefreshTokenService;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final AuthCookieService authCookieService;

    public AuthController(
            AuthService authService,
            RefreshTokenService refreshTokenService,
            AuthCookieService authCookieService
    ) {
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
        this.authCookieService = authCookieService;
    }

    // ==============================
    // REGISTER
    // ==============================

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {

        AuthResponse authResponse =
                authService.register(request);

        String refreshToken =
                refreshTokenService.createRefreshToken(
                        authResponse.user().id()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .createRefreshCookie(refreshToken)
                                .toString()
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(
                        ApiResponse.success(
                                "Account created successfully",
                                authResponse
                        )
                );
    }

    // ==============================
    // LOGIN
    // ==============================

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {

        AuthResponse authResponse =
                authService.login(request);

        String refreshToken =
                refreshTokenService.createRefreshToken(
                        authResponse.user().id()
                );

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .createRefreshCookie(refreshToken)
                                .toString()
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(
                        ApiResponse.success(
                                "Login successful",
                                authResponse
                        )
                );
    }

    // ==============================
    // REFRESH ACCESS TOKEN
    // ==============================

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenResponse>> refresh(
            @CookieValue(
                    name = AuthCookieService.REFRESH_COOKIE_NAME,
                    required = false
            ) String refreshToken
    ) {

        RefreshTokenResult result =
                refreshTokenService.rotateRefreshToken(
                        refreshToken
                );

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .createRefreshCookie(
                                        result.refreshToken()
                                )
                                .toString()
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(
                        ApiResponse.success(
                                "Session refreshed successfully",
                                result.tokenResponse()
                        )
                );
    }

    // ==============================
    // LOGOUT CURRENT SESSION
    // ==============================

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @CookieValue(
                    name = AuthCookieService.REFRESH_COOKIE_NAME,
                    required = false
            ) String refreshToken
    ) {

        refreshTokenService.revokeRefreshToken(refreshToken);

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .clearRefreshCookie()
                                .toString()
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(
                        ApiResponse.<Void>success(
                                "Logged out successfully",
                                null
                        )
                );
    }

    // ==============================
    // LOGOUT ALL SESSIONS
    // ==============================

    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<Void>> logoutAll(
            Authentication authentication
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        refreshTokenService.revokeAllUserTokens(userId);

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .clearRefreshCookie()
                                .toString()
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(
                        ApiResponse.<Void>success(
                                "All refresh sessions revoked",
                                null
                        )
                );
    }

    // ==============================
    // GET CURRENT USER
    // ==============================

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(
            Authentication authentication
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        UserResponse user =
                authService.getCurrentUser(userId);

        return ResponseEntity
                .ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(
                        ApiResponse.success(
                                "User retrieved successfully",
                                user
                        )
                );
    }

    // ==============================
    // AUTHENTICATED USER ID
    // ==============================

    private Long getAuthenticatedUserId(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new UnauthorizedException(
                    "Authentication required"
            );
        }

        try {

            return Long.valueOf(authentication.getName());

        } catch (NumberFormatException ex) {

            throw new UnauthorizedException(
                    "Invalid user session"
            );
        }
    }
}
