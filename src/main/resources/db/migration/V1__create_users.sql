-- Identity accounts for /api/v1/auth and /api/v1/users.
-- PostgreSQL 14+. Passwords and one-time tokens are stored as hashes only.

CREATE FUNCTION set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$;

CREATE TYPE user_status AS ENUM (
    'PENDING_VERIFICATION',
    'ACTIVE',
    'DISABLED',
    'LOCKED'
);

CREATE TABLE users (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email                  VARCHAR(320) NOT NULL,
    username               VARCHAR(64)  NOT NULL,
    password_hash          VARCHAR(255) NOT NULL,
    display_name           VARCHAR(120),
    status                 user_status  NOT NULL DEFAULT 'PENDING_VERIFICATION',
    email_verified         BOOLEAN      NOT NULL DEFAULT FALSE,
    failed_login_attempts  INTEGER      NOT NULL DEFAULT 0,
    locked_until           TIMESTAMPTZ,
    last_login_at          TIMESTAMPTZ,
    password_changed_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at             TIMESTAMPTZ,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT users_email_not_blank CHECK (length(trim(email)) > 0),
    CONSTRAINT users_username_not_blank CHECK (length(trim(username)) > 0),
    CONSTRAINT users_failed_attempts_check CHECK (failed_login_attempts >= 0),
    CONSTRAINT users_deleted_status_check CHECK (
        deleted_at IS NULL OR status = 'DISABLED'
    )
);

-- Soft-deleted accounts release the email and username for a later registration.
CREATE UNIQUE INDEX users_email_active_uidx
    ON users (lower(email))
    WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX users_username_active_uidx
    ON users (lower(username))
    WHERE deleted_at IS NULL;

CREATE INDEX users_status_idx
    ON users (status)
    WHERE deleted_at IS NULL;

CREATE INDEX users_created_at_idx
    ON users (created_at DESC)
    WHERE deleted_at IS NULL;

CREATE TRIGGER users_set_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

COMMENT ON TABLE users IS
    'Identity accounts. DELETE /api/v1/users/{userId} sets deleted_at and does not remove the row.';

COMMENT ON COLUMN users.password_hash IS
    'Password digest (bcrypt or argon2id). Never store or return the password.';

COMMENT ON COLUMN users.status IS
    'PENDING_VERIFICATION after register, ACTIVE after verify-email, DISABLED by an admin, LOCKED after repeated login failures.';

CREATE TABLE email_verification_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT email_verification_tokens_hash_key UNIQUE (token_hash),
    CONSTRAINT email_verification_tokens_expiry_check CHECK (expires_at > created_at)
);

CREATE UNIQUE INDEX email_verification_tokens_one_active_uidx
    ON email_verification_tokens (user_id)
    WHERE used_at IS NULL;

COMMENT ON COLUMN email_verification_tokens.token_hash IS
    'Digest of the verify-email token. The raw token is sent to the user and is not stored.';

CREATE TABLE password_reset_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT password_reset_tokens_hash_key UNIQUE (token_hash),
    CONSTRAINT password_reset_tokens_expiry_check CHECK (expires_at > created_at)
);

CREATE UNIQUE INDEX password_reset_tokens_one_active_uidx
    ON password_reset_tokens (user_id)
    WHERE used_at IS NULL;

COMMENT ON COLUMN password_reset_tokens.token_hash IS
    'Digest of the reset token. Forgot-password must not reveal whether the email exists.';
