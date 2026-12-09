CREATE TABLE profile_action_challenges (
 user_id BIGINT PRIMARY KEY, challenge_id VARCHAR(36) NOT NULL, purpose VARCHAR(20) NOT NULL,
 otp_hash VARCHAR(64) NOT NULL, expires_at DATETIME(6) NOT NULL, sent_at DATETIME(6) NOT NULL,
 attempts INT NOT NULL DEFAULT 0, FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE TABLE github_contribution_cache (
 cache_key VARCHAR(64) PRIMARY KEY, fetched_at DATETIME(6) NOT NULL, payload MEDIUMTEXT NOT NULL
);
