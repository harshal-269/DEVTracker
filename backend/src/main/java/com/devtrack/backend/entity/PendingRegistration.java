
package com.devtrack.backend.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "pending_registrations")
@Getter
@Setter
@NoArgsConstructor
public class PendingRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "challenge_id",
            nullable = false,
            unique = true,
            length = 36
    )
    private String challengeId;

    @Column(
            name = "email",
            nullable = false,
            unique = true,
            length = 254
    )
    private String email;

    @Column(
            name = "display_name",
            nullable = false,
            length = 100
    )
    private String displayName;

    @Column(
            name = "password_hash",
            nullable = false,
            length = 255
    )
    private String passwordHash;

    @Column(
            name = "otp_hash",
            nullable = false,
            length = 64
    )
    private String otpHash;

    @Column(
            name = "otp_expires_at",
            nullable = false
    )
    private LocalDateTime otpExpiresAt;

    @Column(
            name = "registration_expires_at",
            nullable = false
    )
    private LocalDateTime registrationExpiresAt;

    @Column(
            name = "failed_attempts",
            nullable = false
    )
    private int failedAttempts = 0;

    @Column(
            name = "resend_count",
            nullable = false
    )
    private int resendCount = 0;

    @Column(name = "last_otp_sent_at")
    private LocalDateTime lastOtpSentAt;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(
            name = "updated_at",
            nullable = false
    )
    private LocalDateTime updatedAt;
}
