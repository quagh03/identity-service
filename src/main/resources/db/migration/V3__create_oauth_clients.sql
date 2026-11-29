-- OAuth client registration for /api/v1/clients.
-- client_id is the public identifier. id is the internal key.
-- A confidential secret is stored as a hash and shown once, at create or rotate.

CREATE TABLE oauth_clients (
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    client_id                  VARCHAR(128) NOT NULL,
    client_name                VARCHAR(200) NOT NULL,
    client_type                VARCHAR(32)  NOT NULL,
    client_secret_hash         VARCHAR(255),
    status                     VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    access_token_ttl_seconds   INTEGER      NOT NULL DEFAULT 900,
    refresh_token_ttl_seconds  INTEGER      NOT NULL DEFAULT 604800,
    require_pkce               BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    disabled_at                TIMESTAMPTZ,
    CONSTRAINT oauth_clients_client_id_key UNIQUE (client_id),
    CONSTRAINT oauth_clients_client_id_format CHECK (
        client_id = lower(client_id) AND length(trim(client_id)) > 0
    ),
    CONSTRAINT oauth_clients_name_not_blank CHECK (length(trim(client_name)) > 0),
    CONSTRAINT oauth_clients_type_check CHECK (client_type IN ('PUBLIC', 'CONFIDENTIAL')),
    CONSTRAINT oauth_clients_status_check CHECK (status IN ('ACTIVE', 'DISABLED')),
    CONSTRAINT oauth_clients_ttl_check CHECK (
        access_token_ttl_seconds > 0
        AND refresh_token_ttl_seconds > 0
    ),
    CONSTRAINT oauth_clients_secret_by_type CHECK (
        (
            client_type = 'PUBLIC'
            AND client_secret_hash IS NULL
            AND require_pkce
        )
        OR (
            client_type = 'CONFIDENTIAL'
            AND client_secret_hash IS NOT NULL
        )
    ),
    CONSTRAINT oauth_clients_disabled_at_check CHECK (
        (status = 'ACTIVE' AND disabled_at IS NULL)
        OR (status = 'DISABLED' AND disabled_at IS NOT NULL)
    )
);

CREATE TRIGGER oauth_clients_set_updated_at
    BEFORE UPDATE ON oauth_clients
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

COMMENT ON COLUMN oauth_clients.client_secret_hash IS
    'Digest of the confidential client secret. Public clients have no secret. Plaintext is never stored.';

COMMENT ON COLUMN oauth_clients.require_pkce IS
    'Public clients always require PKCE S256. Redirect URIs are matched exactly against oauth_client_redirect_uris.';

COMMENT ON TABLE oauth_clients IS
    'DELETE /api/v1/clients/{clientId} disables the client. The client_id stays reserved.';

CREATE TABLE oauth_client_grant_types (
    oauth_client_id  UUID        NOT NULL REFERENCES oauth_clients (id) ON DELETE CASCADE,
    grant_type       VARCHAR(80) NOT NULL,
    PRIMARY KEY (oauth_client_id, grant_type),
    CONSTRAINT oauth_client_grant_types_check CHECK (
        grant_type IN (
            'authorization_code',
            'refresh_token',
            'client_credentials',
            'urn:ietf:params:oauth:grant-type:token-exchange',
            'urn:ietf:params:oauth:grant-type:device_code'
        )
    )
);

CREATE TABLE oauth_scopes (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name         VARCHAR(150) NOT NULL,
    description  VARCHAR(500),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT oauth_scopes_name_not_blank CHECK (length(trim(name)) > 0)
);

CREATE UNIQUE INDEX oauth_scopes_name_uidx ON oauth_scopes (lower(name));

CREATE TRIGGER oauth_scopes_set_updated_at
    BEFORE UPDATE ON oauth_scopes
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

CREATE TABLE oauth_client_scopes (
    oauth_client_id  UUID NOT NULL REFERENCES oauth_clients (id) ON DELETE CASCADE,
    scope_id         UUID NOT NULL REFERENCES oauth_scopes (id) ON DELETE RESTRICT,
    PRIMARY KEY (oauth_client_id, scope_id)
);

CREATE INDEX oauth_client_scopes_scope_id_idx ON oauth_client_scopes (scope_id);

CREATE TABLE oauth_scope_permissions (
    scope_id       UUID NOT NULL REFERENCES oauth_scopes (id) ON DELETE CASCADE,
    permission_id  UUID NOT NULL REFERENCES permissions (id) ON DELETE RESTRICT,
    PRIMARY KEY (scope_id, permission_id)
);

CREATE INDEX oauth_scope_permissions_permission_id_idx
    ON oauth_scope_permissions (permission_id);

COMMENT ON TABLE oauth_scope_permissions IS
    'Optional map from an OAuth scope to RBAC permissions. openid, profile, and email have no permission rows.';

CREATE TABLE oauth_client_redirect_uris (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    oauth_client_id  UUID          NOT NULL REFERENCES oauth_clients (id) ON DELETE CASCADE,
    redirect_uri     VARCHAR(2048) NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT oauth_client_redirect_uris_not_blank CHECK (length(trim(redirect_uri)) > 0),
    CONSTRAINT oauth_client_redirect_uris_key UNIQUE (oauth_client_id, redirect_uri)
);

COMMENT ON COLUMN oauth_client_redirect_uris.redirect_uri IS
    'Exact redirect URI. Matching is case-sensitive and includes the trailing slash.';

CREATE TABLE oauth_client_audiences (
    oauth_client_id  UUID         NOT NULL REFERENCES oauth_clients (id) ON DELETE CASCADE,
    audience         VARCHAR(200) NOT NULL,
    PRIMARY KEY (oauth_client_id, audience),
    CONSTRAINT oauth_client_audiences_not_blank CHECK (length(trim(audience)) > 0)
);

COMMENT ON TABLE oauth_client_audiences IS
    'Audiences this client may request. Token exchange must reject an audience outside this set.';

CREATE TABLE oauth_client_secret_rotations (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    oauth_client_id  UUID        NOT NULL REFERENCES oauth_clients (id) ON DELETE CASCADE,
    rotated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    rotated_by       UUID        REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX oauth_client_secret_rotations_client_idx
    ON oauth_client_secret_rotations (oauth_client_id, rotated_at DESC);

COMMENT ON TABLE oauth_client_secret_rotations IS
    'Rotation history without secret material. The previous hash is discarded so the old secret cannot be used.';

INSERT INTO oauth_scopes (id, name, description)
VALUES
    (
        'a0000000-0000-4000-8000-000000000201',
        'openid',
        'OpenID Connect authentication. Required for an id_token.'
    ),
    (
        'a0000000-0000-4000-8000-000000000202',
        'profile',
        'Profile claims such as name and preferred_username.'
    ),
    (
        'a0000000-0000-4000-8000-000000000203',
        'email',
        'Email and email_verified claims.'
    );
