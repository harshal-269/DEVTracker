
package com.devtrack.backend.service;

import com.devtrack.backend.config.JwtProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class AuthCookieService {

    public static final String REFRESH_COOKIE_NAME =
            "devtrack_refresh_token";

    private final JwtProperties jwtProperties;
    private final boolean secure;
    private final String sameSite;

    public AuthCookieService(
            JwtProperties jwtProperties,
            @Value("${app.cookie.secure}") boolean secure,
            @Value("${app.cookie.same-site}") String sameSite
    ) {
        this.jwtProperties = jwtProperties;
        this.secure = secure;
        this.sameSite = sameSite;
    }

    // ==============================
    // CREATE REFRESH COOKIE
    // ==============================

    public ResponseCookie createRefreshCookie(
            String refreshToken
    ) {

        return ResponseCookie
                .from(REFRESH_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/api/auth")
                .maxAge(
                        Duration.ofMillis(
                                jwtProperties
                                        .getRefreshTokenExpiration()
                        )
                )
                .build();
    }

    // ==============================
    // CLEAR REFRESH COOKIE
    // ==============================

    public ResponseCookie clearRefreshCookie() {

        return ResponseCookie
                .from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}
