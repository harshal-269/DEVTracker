
package com.devtrack.backend.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;

@Component
public class RestAccessDeniedHandler
        implements AccessDeniedHandler {

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException, ServletException {

        response.setStatus(
                HttpServletResponse.SC_FORBIDDEN
        );

        response.setContentType(
                MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        String message =
                accessDeniedException instanceof CsrfException
                        ? "Invalid or missing CSRF token"
                        : "You do not have permission to access this resource";

        response.getWriter().write("""
                {
                    "success": false,
                    "message": "%s",
                    "data": null,
                    "timestamp": "%s"
                }
                """.formatted(message, Instant.now()));
    }
}
