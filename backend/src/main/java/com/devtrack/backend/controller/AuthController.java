
package com.devtrack.backend.controller;

import com.devtrack.backend.dto.ApiResponse;
import com.devtrack.backend.dto.UserResponse;

import com.devtrack.backend.dto.auth.AuthResponse;
import com.devtrack.backend.dto.auth.LoginRequest;
import com.devtrack.backend.dto.auth.RegisterRequest;
import com.devtrack.backend.dto.auth.RegistrationChallengeResponse;
import com.devtrack.backend.dto.auth.RegistrationSessionResult;
import com.devtrack.backend.dto.auth.VerifyEmailRequest;
import com.devtrack.backend.dto.auth.ResendOtpRequest;
import com.devtrack.backend.dto.auth.RefreshTokenResult;
import com.devtrack.backend.dto.auth.TokenResponse;

import com.devtrack.backend.exception.UnauthorizedException;

import com.devtrack.backend.service.AuthCookieService;
import com.devtrack.backend.service.AuthService;
import com.devtrack.backend.service.RefreshTokenService;
import com.devtrack.backend.service.RegistrationService;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RegistrationService registrationService;
    private final RefreshTokenService refreshTokenService;
    private final AuthCookieService authCookieService;

    public AuthController(
            AuthService authService,
            RegistrationService registrationService,
            RefreshTokenService refreshTokenService,
            AuthCookieService authCookieService
    ) {
        this.authService = authService;
        this.registrationService = registrationService;
        this.refreshTokenService = refreshTokenService;
        this.authCookieService = authCookieService;
    }

    // ==========================================
    // REGISTER - SEND OTP ONLY
    // ==========================================

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegistrationChallengeResponse>>
    register(@Valid @RequestBody RegisterRequest request) {

        RegistrationChallengeResponse result =
                registrationService.initiateRegistration(request);

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Verification code sent",
                                result
                        )
                );
    }

    // ==========================================
    // VERIFY OTP AND CREATE ACCOUNT
    // ==========================================

    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<AuthResponse>>
    verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {

        RegistrationSessionResult result =
                registrationService.verifyEmail(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .createRefreshCookie(result.refreshToken())
                                .toString()
                )
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Email verified and account created successfully",
                                result.authResponse()
                        )
                );
    }

    // ==========================================
    // RESEND OTP
    // ==========================================

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<RegistrationChallengeResponse>>
    resendOtp(@Valid @RequestBody ResendOtpRequest request) {

        RegistrationChallengeResponse result =
                registrationService.resendOtp(request);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "New verification code sent",
                                result
                        )
                );
    }

    // ==========================================
    // LOGIN
    // ==========================================

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>>
    login(@Valid @RequestBody LoginRequest request) {

        AuthResponse result = authService.login(request);

        String refreshToken =
                refreshTokenService.createRefreshToken(
                        result.user().id()
                );

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .createRefreshCookie(refreshToken)
                                .toString()
                )
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Login successful",
                                result
                        )
                );
    }

    // ==========================================
    // REFRESH ACCESS TOKEN
    // ==========================================

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenResponse>>
    refresh(
            @CookieValue(
                    name = AuthCookieService.REFRESH_COOKIE_NAME,
                    required = false
            )
            String refreshToken
    ) {

        RefreshTokenResult result =
                refreshTokenService.rotateRefreshToken(refreshToken);

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .createRefreshCookie(result.refreshToken())
                                .toString()
                )
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Session refreshed successfully",
                                result.tokenResponse()
                        )
                );
    }

    // ==========================================
    // LOGOUT
    // ==========================================

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>>
    logout(
            @CookieValue(
                    name = AuthCookieService.REFRESH_COOKIE_NAME,
                    required = false
            )
            String refreshToken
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
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.<Void>success(
                                "Logged out successfully",
                                null
                        )
                );
    }

    // ==========================================
    // LOGOUT ALL SESSIONS
    // ==========================================

    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<Void>>
    logoutAll(Authentication authentication) {

        Long userId = extractUserId(authentication);

        refreshTokenService.revokeAllUserTokens(userId);

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieService
                                .clearRefreshCookie()
                                .toString()
                )
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.<Void>success(
                                "All refresh sessions revoked",
                                null
                        )
                );
    }

    // ==========================================
    // GET CURRENT USER
    // ==========================================

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>>
    getCurrentUser(Authentication authentication) {

        Long userId = extractUserId(authentication);

        UserResponse result =
                authService.getCurrentUser(userId);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "User retrieved successfully",
                                result
                        )
                );
    }

    // ==========================================
    // EXTRACT AUTHENTICATED USER ID
    // ==========================================

    private Long extractUserId(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new UnauthorizedException(
                    "Authentication required"
            );
        }

        try {
            return Long.valueOf(authentication.getName());

        } catch (NumberFormatException exception) {

            throw new UnauthorizedException(
                    "Invalid authentication"
            );
        }
    }
}
