-- Sessions for /api/v1/sessions.
-- current is derived by comparing the caller's session with the row, not stored.

CREATE TABLE user_sessions (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    refresh_token_family_id UUID,
    device_name             VARCHAR(200),
    ip_address              VARCHAR(45),
    user_agent              VARCHAR(512),
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    last_accessed_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at              TIMESTAMPTZ  NOT NULL,
    revoked_at              TIMESTAMPTZ,
    CONSTRAINT user_sessions_expiry_check CHECK (expires_at > created_at),
    CONSTRAINT user_sessions_access_check CHECK (last_accessed_at >= created_at)
);

CREATE INDEX user_sessions_user_active_idx
    ON user_sessions (user_id, last_accessed_at DESC)
    WHERE revoked_at IS NULL;

CREATE INDEX user_sessions_family_idx
    ON user_sessions (refresh_token_family_id)
    WHERE refresh_token_family_id IS NOT NULL;

ALTER TABLE refresh_tokens
    ADD CONSTRAINT refresh_tokens_session_id_fkey
        FOREIGN KEY (session_id) REFERENCES user_sessions (id) ON DELETE SET NULL;

COMMENT ON TABLE user_sessions IS
    'A user can revoke only their own session. Admin revoke is a separate permission check in the service.';
