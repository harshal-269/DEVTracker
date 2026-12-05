
package com.devtrack.backend.security;

import com.devtrack.backend.exception.ConflictException;
import com.devtrack.backend.exception.UnauthorizedException;
import com.devtrack.backend.service.AuthCookieService;
import com.devtrack.backend.service.GoogleSessionService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2AuthenticationSuccessHandler
        implements AuthenticationSuccessHandler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    OAuth2AuthenticationSuccessHandler.class
            );

    private final GoogleSessionService googleSessionService;
    private final AuthCookieService authCookieService;

    private final OAuth2AuthenticationFailureHandler failureHandler;

    private final String frontendUrl;

    public OAuth2AuthenticationSuccessHandler(
            GoogleSessionService googleSessionService,
            AuthCookieService authCookieService,
            OAuth2AuthenticationFailureHandler failureHandler,
            @Value("${app.frontend.url}") String frontendUrl
    ) {

        this.googleSessionService = googleSessionService;
        this.authCookieService = authCookieService;
        this.failureHandler = failureHandler;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {

        // ==============================
        // VALIDATE GOOGLE AUTHENTICATION
        // ==============================

        if (!(authentication instanceof
                OAuth2AuthenticationToken oauthToken)

                || !"google".equals(
                oauthToken
                        .getAuthorizedClientRegistrationId()
        )

                || !(authentication.getPrincipal()
                instanceof OidcUser oidcUser)) {

            failureHandler.redirectFailure(
                    request,
                    response,
                    "google_auth_failed"
            );

            return;
        }

        ResponseCookie refreshCookie;

        try {

            // ==============================
            // CREATE GOOGLE USER SESSION
            // ==============================

            String refreshToken =
                    googleSessionService
                            .createGoogleSession(oidcUser);

            refreshCookie =
                    authCookieService
                            .createRefreshCookie(refreshToken);

        } catch (ConflictException exception) {

            failureHandler.redirectFailure(
                    request,
                    response,
                    "account_exists"
            );

            return;

        } catch (UnauthorizedException exception) {

            failureHandler.redirectFailure(
                    request,
                    response,
                    "account_unavailable"
            );

            return;

        } catch (RuntimeException exception) {

            log.error(
                    "Google session creation failed: {}",
                    exception.getClass().getSimpleName()
            );

            failureHandler.redirectFailure(
                    request,
                    response,
                    "google_auth_failed"
            );

            return;
        }

        // ==============================
        // CLEAR TEMPORARY OAUTH SESSION
        // ==============================

        SecurityContextHolder.clearContext();

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        // ==============================
        // SEND REFRESH TOKEN COOKIE
        // ==============================

        response.addHeader(
                HttpHeaders.SET_COOKIE,
                refreshCookie.toString()
        );

        response.setHeader(
                HttpHeaders.CACHE_CONTROL,
                "no-store"
        );

        // ==============================
        // REDIRECT TO FRONTEND
        // ==============================

        response.sendRedirect(
                frontendUrl + "/auth/callback?status=success"
        );
    }
}
