CREATE TABLE follow (
    follower_id BIGINT NOT NULL REFERENCES users(id),
    followed_id BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (follower_id, followed_id),
    CONSTRAINT chk_follow_distinct_users CHECK (follower_id <> followed_id)
);

CREATE INDEX idx_follow_followed_id ON follow (followed_id, follower_id);
