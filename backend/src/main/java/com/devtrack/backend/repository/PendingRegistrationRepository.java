
package com.devtrack.backend.repository;

import com.devtrack.backend.entity.PendingRegistration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PendingRegistrationRepository
        extends JpaRepository<PendingRegistration, Long> {

    // ==========================================
    // FIND PENDING REGISTRATIONS
    // ==========================================

    Optional<PendingRegistration> findByEmailIgnoreCase(
            String email
    );

    Optional<PendingRegistration> findByChallengeId(
            String challengeId
    );

    boolean existsByEmailIgnoreCase(
            String email
    );

    // ==========================================
    // LOCK REGISTRATION FOR VERIFICATION
    // ==========================================

    @Query(
            value = """
                    SELECT *
                    FROM pending_registrations
                    WHERE challenge_id = :challengeId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<PendingRegistration> findByChallengeIdForUpdate(
            @Param("challengeId") String challengeId
    );

    // ==========================================
    // LOCK REGISTRATION BY NORMALIZED EMAIL
    // ==========================================

    @Query(
            value = """
                    SELECT *
                    FROM pending_registrations
                    WHERE email = :email
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<PendingRegistration> findByEmailForUpdate(
            @Param("email") String email
    );

    // ==========================================
    // DELETE EXPIRED REGISTRATIONS
    // ==========================================

    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Query("""
            DELETE FROM PendingRegistration p
            WHERE p.registrationExpiresAt <= :now
            """)
    int deleteExpiredRegistrations(
            @Param("now") LocalDateTime now
    );
}
