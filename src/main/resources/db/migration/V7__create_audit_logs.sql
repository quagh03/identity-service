-- Append-only audit for /api/v1/audit-logs.
-- actor_id has no foreign key so the log survives account removal.
-- Do not write passwords, client secrets, authorization codes, or tokens into metadata.

CREATE TABLE audit_logs (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id     VARCHAR(128),
    actor_type   VARCHAR(32)  NOT NULL,
    action       VARCHAR(64)  NOT NULL,
    resource     VARCHAR(64)  NOT NULL,
    resource_id  VARCHAR(128),
    result       VARCHAR(32)  NOT NULL,
    ip_address   VARCHAR(45),
    user_agent   VARCHAR(512),
    metadata     JSONB        NOT NULL DEFAULT '{}',
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT audit_logs_actor_type_check CHECK (
        actor_type IN ('USER', 'CLIENT', 'ANONYMOUS', 'SYSTEM')
    ),
    CONSTRAINT audit_logs_result_check CHECK (result IN ('SUCCESS', 'FAILURE')),
    CONSTRAINT audit_logs_action_not_blank CHECK (length(trim(action)) > 0),
    CONSTRAINT audit_logs_resource_not_blank CHECK (length(trim(resource)) > 0),
    CONSTRAINT audit_logs_metadata_object_check CHECK (jsonb_typeof(metadata) = 'object')
);

CREATE INDEX audit_logs_created_at_idx
    ON audit_logs (created_at DESC);

CREATE INDEX audit_logs_actor_created_idx
    ON audit_logs (actor_id, created_at DESC)
    WHERE actor_id IS NOT NULL;

CREATE INDEX audit_logs_action_created_idx
    ON audit_logs (action, created_at DESC);

CREATE FUNCTION prevent_audit_log_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'audit_logs is append-only'
        USING ERRCODE = 'restrict_violation';
END;
$$;

CREATE TRIGGER audit_logs_append_only
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW
    EXECUTE FUNCTION prevent_audit_log_mutation();

COMMENT ON TABLE audit_logs IS
    'Insert only. A retention job must disable audit_logs_append_only before deleting old rows.';
