CREATE TABLE password_reset_tokens (
 user_id BIGINT NOT NULL PRIMARY KEY,
 challenge_id VARCHAR(36) NOT NULL UNIQUE,
 otp_hash CHAR(64) NOT NULL,
 expires_at DATETIME(6) NOT NULL,
 window_start DATETIME(6) NOT NULL,
 sent_at DATETIME(6) NOT NULL,
 sends INT NOT NULL,
 attempts INT NOT NULL DEFAULT 0,
 reset_hash CHAR(64) NULL,
 reset_expires DATETIME(6) NULL,
 consumed BOOLEAN NOT NULL DEFAULT FALSE,
 CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
