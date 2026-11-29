-- Runtime grants for /api/v1/auth and /oauth2.
-- Opaque refresh tokens and authorization codes are stored as digests.
-- Access tokens are JWTs: only the jti and claims needed for revoke/introspect are stored.
-- Rows are revoked, not deleted. A later retention migration can purge expired rows.

CREATE TABLE refresh_tokens (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    family_id        UUID         NOT NULL,
    parent_id        UUID         REFERENCES refresh_tokens (id) ON DELETE SET NULL,
    user_id          UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    oauth_client_id  UUID         REFERENCES oauth_clients (id) ON DELETE RESTRICT,
    session_id       UUID,
    token_hash       VARCHAR(128) NOT NULL,
    scope            TEXT,
    issued_via       VARCHAR(32)  NOT NULL,
    issued_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at       TIMESTAMPTZ  NOT NULL,
    revoked_at       TIMESTAMPTZ,
    replaced_by_id   UUID         REFERENCES refresh_tokens (id) ON DELETE SET NULL,
    reuse_detected_at TIMESTAMPTZ,
    CONSTRAINT refresh_tokens_hash_key UNIQUE (token_hash),
    CONSTRAINT refresh_tokens_issued_via_check CHECK (
        issued_via IN ('PASSWORD', 'AUTHORIZATION_CODE', 'REFRESH_TOKEN')
    ),
    CONSTRAINT refresh_tokens_expiry_check CHECK (expires_at > issued_at),
    CONSTRAINT refresh_tokens_oauth_scope_check CHECK (
        oauth_client_id IS NULL
        OR (scope IS NOT NULL AND length(trim(scope)) > 0)
    ),
    CONSTRAINT refresh_tokens_reuse_check CHECK (
        reuse_detected_at IS NULL OR revoked_at IS NOT NULL
    )
);

CREATE INDEX refresh_tokens_family_idx ON refresh_tokens (family_id);

CREATE INDEX refresh_tokens_user_active_idx
    ON refresh_tokens (user_id)
    WHERE revoked_at IS NULL;

CREATE INDEX refresh_tokens_client_idx
    ON refresh_tokens (oauth_client_id)
    WHERE oauth_client_id IS NOT NULL;

CREATE INDEX refresh_tokens_session_idx
    ON refresh_tokens (session_id)
    WHERE session_id IS NOT NULL;

COMMENT ON COLUMN refresh_tokens.token_hash IS
    'Digest of the opaque refresh token. Presenting a revoked token is reuse: revoke the whole family_id.';

COMMENT ON COLUMN refresh_tokens.session_id IS
    'Optional link to user_sessions. The foreign key is added in V5.';

COMMENT ON COLUMN refresh_tokens.oauth_client_id IS
    'Null for a first-party /api/v1/auth login. Set for tokens issued at /oauth2/token.';

CREATE TABLE oauth_authorization_codes (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code_hash              VARCHAR(128)  NOT NULL,
    oauth_client_id        UUID          NOT NULL REFERENCES oauth_clients (id) ON DELETE RESTRICT,
    user_id                UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    redirect_uri           VARCHAR(2048) NOT NULL,
    scope                  TEXT          NOT NULL,
    nonce                  VARCHAR(255),
    code_challenge         VARCHAR(128),
    code_challenge_method  VARCHAR(16),
    expires_at             TIMESTAMPTZ   NOT NULL,
    used_at                TIMESTAMPTZ,
    created_at             TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT oauth_authorization_codes_hash_key UNIQUE (code_hash),
    CONSTRAINT oauth_authorization_codes_scope_check CHECK (length(trim(scope)) > 0),
    CONSTRAINT oauth_authorization_codes_expiry_check CHECK (expires_at > created_at),
    CONSTRAINT oauth_authorization_codes_pkce_check CHECK (
        (
            code_challenge IS NULL
            AND code_challenge_method IS NULL
        )
        OR (
            code_challenge IS NOT NULL
            AND code_challenge_method = 'S256'
        )
    )
);

CREATE INDEX oauth_authorization_codes_client_idx
    ON oauth_authorization_codes (oauth_client_id);

CREATE INDEX oauth_authorization_codes_user_idx
    ON oauth_authorization_codes (user_id);

COMMENT ON TABLE oauth_authorization_codes IS
    'Single-use authorization codes. PKCE plain is rejected. Public clients must send a S256 challenge.';

COMMENT ON COLUMN oauth_authorization_codes.code_hash IS
    'Digest of the authorization code. The raw code is returned once on the redirect.';

COMMENT ON COLUMN oauth_authorization_codes.nonce IS
    'OIDC nonce echoed into the id_token when the authorize request included one.';

CREATE TABLE oauth_consents (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    oauth_client_id  UUID        NOT NULL REFERENCES oauth_clients (id) ON DELETE RESTRICT,
    scope            TEXT        NOT NULL,
    granted_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at       TIMESTAMPTZ,
    CONSTRAINT oauth_consents_user_client_key UNIQUE (user_id, oauth_client_id),
    CONSTRAINT oauth_consents_scope_check CHECK (length(trim(scope)) > 0)
);

CREATE INDEX oauth_consents_client_idx ON oauth_consents (oauth_client_id);

COMMENT ON TABLE oauth_consents IS
    'Latest scope grant for a user and client. scope is a snapshot, not a live join to oauth_scopes.';

CREATE TABLE access_tokens (
    id                 UUID PRIMARY KEY,
    user_id            UUID,
    oauth_client_id    UUID         REFERENCES oauth_clients (id) ON DELETE RESTRICT,
    refresh_token_id   UUID         REFERENCES refresh_tokens (id) ON DELETE SET NULL,
    subject            VARCHAR(255) NOT NULL,
    authorized_party   VARCHAR(128),
    audience           TEXT[]       NOT NULL,
    scope              TEXT,
    token_kind         VARCHAR(32)  NOT NULL,
    actor_subject      VARCHAR(255),
    issued_via         VARCHAR(32)  NOT NULL,
    issued_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at         TIMESTAMPTZ  NOT NULL,
    revoked_at         TIMESTAMPTZ,
    CONSTRAINT access_tokens_user_fkey FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT access_tokens_kind_check CHECK (token_kind IN ('USER', 'CLIENT', 'DELEGATED')),
    CONSTRAINT access_tokens_issued_via_check CHECK (
        issued_via IN (
            'PASSWORD',
            'AUTHORIZATION_CODE',
            'REFRESH_TOKEN',
            'CLIENT_CREDENTIALS',
            'TOKEN_EXCHANGE'
        )
    ),
    CONSTRAINT access_tokens_expiry_check CHECK (expires_at > issued_at),
    CONSTRAINT access_tokens_audience_check CHECK (cardinality(audience) > 0),
    CONSTRAINT access_tokens_refresh_only_for_user CHECK (
        refresh_token_id IS NULL OR token_kind = 'USER'
    ),
    CONSTRAINT access_tokens_subject_not_blank CHECK (length(trim(subject)) > 0),
    CONSTRAINT access_tokens_kind_shape_check CHECK (
        (
            token_kind = 'USER'
            AND user_id IS NOT NULL
            AND actor_subject IS NULL
        )
        OR (
            token_kind = 'CLIENT'
            AND user_id IS NULL
            AND actor_subject IS NULL
            AND issued_via = 'CLIENT_CREDENTIALS'
        )
        OR (
            token_kind = 'DELEGATED'
            AND user_id IS NOT NULL
            AND actor_subject IS NOT NULL
            AND issued_via = 'TOKEN_EXCHANGE'
        )
    )
);

CREATE INDEX access_tokens_user_active_idx
    ON access_tokens (user_id)
    WHERE revoked_at IS NULL AND user_id IS NOT NULL;

CREATE INDEX access_tokens_client_idx
    ON access_tokens (oauth_client_id)
    WHERE oauth_client_id IS NOT NULL;

CREATE INDEX access_tokens_refresh_idx
    ON access_tokens (refresh_token_id)
    WHERE refresh_token_id IS NOT NULL;

CREATE INDEX access_tokens_expiry_idx
    ON access_tokens (expires_at)
    WHERE revoked_at IS NULL;

COMMENT ON COLUMN access_tokens.id IS
    'JWT jti. The signed access token and id_token are not stored.';

COMMENT ON COLUMN access_tokens.token_kind IS
    'USER for /api/v1/auth and authorization_code, CLIENT for client_credentials, DELEGATED for RFC 8693.';

COMMENT ON COLUMN access_tokens.actor_subject IS
    'act.sub of a delegated token. The actor is the client exchanging the subject token.';

COMMENT ON COLUMN access_tokens.audience IS
    'JWT aud. Token exchange must set this to the requested audience and nowhere broader.';
