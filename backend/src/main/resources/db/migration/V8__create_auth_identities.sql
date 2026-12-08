CREATE TABLE auth_identities (
 provider VARCHAR(20) NOT NULL, provider_id VARCHAR(255) NOT NULL, user_id BIGINT NOT NULL,
 PRIMARY KEY(provider, provider_id), UNIQUE KEY uk_identity_user_provider(user_id, provider),
 FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);
INSERT INTO auth_identities(provider,provider_id,user_id)
 SELECT auth_provider,provider_id,id FROM users WHERE auth_provider IN ('GOOGLE','GITHUB') AND provider_id IS NOT NULL;
CREATE TABLE auth_link_challenges (
 user_id BIGINT PRIMARY KEY, challenge_id VARCHAR(36) NOT NULL UNIQUE,
 provider VARCHAR(20) NOT NULL, provider_id VARCHAR(255) NOT NULL, email VARCHAR(254) NOT NULL,
 otp_hash VARCHAR(64) NOT NULL, expires_at DATETIME(6) NOT NULL, sent_at DATETIME(6) NOT NULL,
 attempts INT NOT NULL DEFAULT 0, consumed BOOLEAN NOT NULL DEFAULT FALSE,
 FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);
