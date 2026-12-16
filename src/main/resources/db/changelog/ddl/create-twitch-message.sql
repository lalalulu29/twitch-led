CREATE TABLE twitch_message (
    id BIGSERIAL PRIMARY KEY,
    uuid UUID NOT NULL,
    username VARCHAR(255) NOT NULL,
    type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    assigned_at TIMESTAMP,
    completed_at TIMESTAMP
);

CREATE INDEX idx_twitch_message_status ON twitch_message(status);
CREATE INDEX idx_twitch_message_type ON twitch_message(type);
CREATE INDEX idx_twitch_message_created_at ON twitch_message(created_at);