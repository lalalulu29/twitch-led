create table twitch_user(
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(100) UNIQUE,
    username VARCHAR(255) NOT NULL,
    role VARCHAR(100) NOT NULL,
    score NUMERIC(10,4) NOT NULL DEFAULT 1.0,
    validation_passed_count INT NOT NULL DEFAULT 0,
    validation_failed_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    last_validation_at TIMESTAMP,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_twitch_user_id
    ON twitch_user (user_id);

CREATE INDEX IF NOT EXISTS idx_twitch_user_username
    ON twitch_user (username);

CREATE INDEX IF NOT EXISTS idx_twitch_user_role
    ON twitch_user (role);

CREATE INDEX IF NOT EXISTS idx_twitch_user_score
    ON twitch_user (score);