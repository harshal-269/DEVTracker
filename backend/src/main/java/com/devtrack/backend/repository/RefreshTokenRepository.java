
package com.devtrack.backend.repository;

import com.devtrack.backend.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findAllByUserIdAndRevokedFalse(
            Long userId
    );

    long deleteByExpiresAtBefore(LocalDateTime dateTime);

    @Modifying
    @Query("""
            UPDATE RefreshToken t
            SET t.revoked = true
            WHERE t.tokenHash = :tokenHash
            AND t.revoked = false
            AND t.expiresAt > :now
            """)
    int revokeActiveToken(
            @Param("tokenHash") String tokenHash,
            @Param("now") LocalDateTime now
    );

    @Modifying
    @Query("""
            UPDATE RefreshToken t
            SET t.revoked = true
            WHERE t.tokenHash = :tokenHash
            AND t.revoked = false
            """)
    int revokeByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    @Modifying
    @Query("""
            UPDATE RefreshToken t
            SET t.revoked = true
            WHERE t.user.id = :userId
            AND t.revoked = false
            """)
    int revokeAllByUserId(
            @Param("userId") Long userId
    );
}
