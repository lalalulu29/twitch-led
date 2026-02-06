CREATE TABLE twitch_message (
    id BIGSERIAL PRIMARY KEY,

    username VARCHAR(255),

    type VARCHAR(100),

    payload JSONB,

    status VARCHAR(100),

    created_at TIMESTAMP,
    assigned_at TIMESTAMP,
    completed_at TIMESTAMP
);

CREATE INDEX idx_twitch_message_status ON twitch_message(status);
CREATE INDEX idx_twitch_message_type ON twitch_message(type);
CREATE INDEX idx_twitch_message_created_at ON twitch_message(created_at);