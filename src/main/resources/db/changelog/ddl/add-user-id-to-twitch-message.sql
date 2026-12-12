ALTER TABLE twitch_message
    ADD COLUMN IF NOT EXISTS user_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_twitch_message_user_id
    ON twitch_message (user_id);

ALTER TABLE twitch_message
    ADD CONSTRAINT fk_twitch_message_user
    FOREIGN KEY (user_id) REFERENCES twitch_user(id);