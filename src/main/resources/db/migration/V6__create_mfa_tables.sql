-- TOTP factors and login challenges for /api/v1/mfa.
-- The shared secret is ciphertext. Read APIs must not return it after enroll.

CREATE TABLE mfa_factors (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    factor_type         VARCHAR(32) NOT NULL,
    status              VARCHAR(32) NOT NULL,
    secret_ciphertext   TEXT        NOT NULL,
    verified_at         TIMESTAMPTZ,
    disabled_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT mfa_factors_type_check CHECK (factor_type IN ('TOTP')),
    CONSTRAINT mfa_factors_status_check CHECK (status IN ('PENDING', 'ACTIVE', 'DISABLED')),
    CONSTRAINT mfa_factors_secret_not_blank CHECK (length(trim(secret_ciphertext)) > 0),
    CONSTRAINT mfa_factors_status_timestamps_check CHECK (
        (status = 'PENDING' AND verified_at IS NULL AND disabled_at IS NULL)
        OR (status = 'ACTIVE' AND verified_at IS NOT NULL AND disabled_at IS NULL)
        OR (status = 'DISABLED' AND disabled_at IS NOT NULL)
    )
);

CREATE UNIQUE INDEX mfa_factors_one_pending_totp_uidx
    ON mfa_factors (user_id)
    WHERE factor_type = 'TOTP' AND status = 'PENDING';

CREATE UNIQUE INDEX mfa_factors_one_active_totp_uidx
    ON mfa_factors (user_id)
    WHERE factor_type = 'TOTP' AND status = 'ACTIVE';

CREATE INDEX mfa_factors_user_idx ON mfa_factors (user_id);

CREATE TRIGGER mfa_factors_set_updated_at
    BEFORE UPDATE ON mfa_factors
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

COMMENT ON COLUMN mfa_factors.secret_ciphertext IS
    'Application ciphertext of the TOTP shared secret. The database does not store the Base32 secret.';

CREATE TABLE mfa_challenges (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    factor_id      UUID        NOT NULL REFERENCES mfa_factors (id) ON DELETE CASCADE,
    purpose        VARCHAR(32) NOT NULL,
    expires_at     TIMESTAMPTZ NOT NULL,
    consumed_at    TIMESTAMPTZ,
    attempt_count  INTEGER     NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT mfa_challenges_purpose_check CHECK (purpose IN ('LOGIN', 'STEP_UP')),
    CONSTRAINT mfa_challenges_attempts_check CHECK (attempt_count >= 0),
    CONSTRAINT mfa_challenges_expiry_check CHECK (expires_at > created_at)
);

CREATE INDEX mfa_challenges_user_open_idx
    ON mfa_challenges (user_id, expires_at)
    WHERE consumed_at IS NULL;

COMMENT ON TABLE mfa_challenges IS
    'Short-lived MFA challenge. The TOTP code itself is not stored.';
