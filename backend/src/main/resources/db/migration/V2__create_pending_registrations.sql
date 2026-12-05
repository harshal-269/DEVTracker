
CREATE TABLE pending_registrations (

    id BIGINT NOT NULL AUTO_INCREMENT,

    challenge_id VARCHAR(36) NOT NULL,

    email VARCHAR(254) NOT NULL,

    display_name VARCHAR(100) NOT NULL,

    password_hash VARCHAR(255) NOT NULL,

    otp_hash VARCHAR(64) NOT NULL,

    otp_expires_at DATETIME(6) NOT NULL,

    registration_expires_at DATETIME(6) NOT NULL,

    failed_attempts INT NOT NULL DEFAULT 0,

    resend_count INT NOT NULL DEFAULT 0,

    last_otp_sent_at DATETIME(6),

    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    PRIMARY KEY (id),

    CONSTRAINT uk_pending_registration_email
        UNIQUE (email),

    CONSTRAINT uk_pending_registration_challenge
        UNIQUE (challenge_id),

    INDEX idx_pending_registration_expiry
        (registration_expires_at)

);
