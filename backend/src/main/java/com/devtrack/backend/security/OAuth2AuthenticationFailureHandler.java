
package com.devtrack.backend.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2AuthenticationFailureHandler
        implements AuthenticationFailureHandler {

    private final String frontendUrl;

    public OAuth2AuthenticationFailureHandler(
            @Value("${app.frontend.url}") String frontendUrl
    ) {
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException, ServletException {

        redirectFailure(
                request,
                response,
                "oauth_failed"
        );
    }

    public void redirectFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            String errorCode
    ) throws IOException {

        SecurityContextHolder.clearContext();

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        String safeErrorCode = switch (errorCode) {

            case "account_exists" -> "account_exists";
            case "link_pending" -> "link_pending";
            case "link_email_failed" -> "link_email_failed";

            case "account_unavailable" ->
                    "account_unavailable";

            default -> "oauth_failed";
        };

        response.setHeader(
                "Cache-Control",
                "no-store"
        );

        response.sendRedirect(
                frontendUrl
                        + "/auth/callback?error="
                        + safeErrorCode
        );
    }
}
