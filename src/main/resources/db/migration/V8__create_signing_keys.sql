-- Signing keys for /.well-known/jwks.json and JWT issuance.
-- JWKS publishes the public key only. No key material is inserted by this migration.

CREATE TABLE signing_keys (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kid                     VARCHAR(64) NOT NULL,
    algorithm               VARCHAR(16) NOT NULL,
    public_key_pem          TEXT        NOT NULL,
    private_key_ciphertext  TEXT        NOT NULL,
    status                  VARCHAR(32) NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    retired_at              TIMESTAMPTZ,
    CONSTRAINT signing_keys_kid_key UNIQUE (kid),
    CONSTRAINT signing_keys_algorithm_check CHECK (algorithm IN ('RS256')),
    CONSTRAINT signing_keys_status_check CHECK (
        status IN ('ACTIVE', 'VERIFY_ONLY', 'RETIRED')
    ),
    CONSTRAINT signing_keys_public_not_blank CHECK (length(trim(public_key_pem)) > 0),
    CONSTRAINT signing_keys_private_not_blank CHECK (length(trim(private_key_ciphertext)) > 0),
    CONSTRAINT signing_keys_retired_at_check CHECK (
        (status = 'RETIRED' AND retired_at IS NOT NULL)
        OR (status <> 'RETIRED' AND retired_at IS NULL)
    )
);

CREATE UNIQUE INDEX signing_keys_one_active_uidx
    ON signing_keys (status)
    WHERE status = 'ACTIVE';

CREATE TRIGGER signing_keys_set_updated_at
    BEFORE UPDATE ON signing_keys
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

COMMENT ON COLUMN signing_keys.private_key_ciphertext IS
    'Application ciphertext of the RSA private key. Never select this column for JWKS.';

COMMENT ON COLUMN signing_keys.status IS
    'ACTIVE signs new tokens. VERIFY_ONLY still appears in JWKS until outstanding tokens expire. RETIRED does not.';
