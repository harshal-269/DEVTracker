
package com.devtrack.backend.security;

import com.devtrack.backend.service.RateLimitService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

public class AuthRateLimitFilter
        extends OncePerRequestFilter {

    private static final Duration WINDOW =
            Duration.ofMinutes(15);

    private final RateLimitService rateLimitService;

    public AuthRateLimitFilter(
            RateLimitService rateLimitService
    ) {
        this.rateLimitService = rateLimitService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if (!"POST".equalsIgnoreCase(
                request.getMethod()
        )) {

            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getServletPath();

        int maxRequests = switch (path) {

            case "/api/auth/register" -> 5;

            case "/api/auth/verify-email" -> 20;

            case "/api/auth/resend-otp" -> 10;

            case "/api/auth/login", "/api/auth/verify-account-link" -> 10;
            case "/api/auth/forgot-password", "/api/auth/resend-reset-otp" -> 5;
            case "/api/auth/verify-reset-otp", "/api/auth/reset-password" -> 10;

            default -> 0;
        };

        if (maxRequests == 0) {

            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = request.getRemoteAddr();

        String key = path + ":" + clientIp;

        boolean allowed = rateLimitService.isAllowed(
                key,
                maxRequests,
                WINDOW
        );

        if (!allowed) {

            response.setStatus(429);

            response.setContentType("application/json");

            response.setCharacterEncoding("UTF-8");

            response.setHeader(
                    "Cache-Control",
                    "no-store"
            );

            response.setHeader(
                    "Retry-After",
                    "900"
            );

            response.getWriter().write("""
                    {
                        "success": false,
                        "message": "Too many requests. Please try again later.",
                        "data": null,
                        "timestamp": "%s"
                    }
                    """.formatted(Instant.now()));

            return;
        }

        filterChain.doFilter(request, response);
    }
}
