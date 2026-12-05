
package com.devtrack.backend.service;

import com.devtrack.backend.repository.PendingRegistrationRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@Slf4j
public class AuthCleanupService {

    private final PendingRegistrationRepository pendingRepository;

    private final RefreshTokenService refreshTokenService;

    private final RateLimitService rateLimitService;

    public AuthCleanupService(
            PendingRegistrationRepository pendingRepository,
            RefreshTokenService refreshTokenService,
            RateLimitService rateLimitService
    ) {

        this.pendingRepository = pendingRepository;
        this.refreshTokenService = refreshTokenService;
        this.rateLimitService = rateLimitService;
    }

    // DELETE EXPIRED PENDING REGISTRATIONS

    @Scheduled(
            fixedDelay = 300_000,
            initialDelay = 30_000
    )
    @Transactional
    public void cleanupExpiredRegistrations() {

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        int deleted =
                pendingRepository.deleteExpiredRegistrations(
                        now
                );

        if (deleted > 0) {

            log.info(
                    "Removed {} expired pending registrations",
                    deleted
            );
        }
    }

    // DELETE EXPIRED REFRESH TOKENS

    @Scheduled(
            fixedDelay = 3_600_000,
            initialDelay = 60_000
    )
    public void cleanupExpiredRefreshTokens() {

        refreshTokenService.deleteExpiredTokens();
    }

    // CLEAN RATE LIMIT CACHE

    @Scheduled(
            fixedDelay = 300_000,
            initialDelay = 60_000
    )
    public void cleanupRateLimits() {

        rateLimitService.cleanupExpiredEntries();
    }
}
