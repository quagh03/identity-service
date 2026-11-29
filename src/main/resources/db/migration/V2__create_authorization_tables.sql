-- RBAC for /api/v1/roles, /api/v1/permissions, and user role assignment.
-- Authorization decisions are computed at request time and are not stored.
-- A caller cannot supply their own roles or permissions.

CREATE TABLE roles (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name         VARCHAR(100) NOT NULL,
    description  VARCHAR(500),
    system_role  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT roles_name_not_blank CHECK (length(trim(name)) > 0)
);

CREATE UNIQUE INDEX roles_name_uidx ON roles (lower(name));

CREATE TRIGGER roles_set_updated_at
    BEFORE UPDATE ON roles
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

CREATE TABLE permissions (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name         VARCHAR(150) NOT NULL,
    resource     VARCHAR(100) NOT NULL,
    action       VARCHAR(50)  NOT NULL,
    description  VARCHAR(500),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT permissions_name_not_blank CHECK (length(trim(name)) > 0),
    CONSTRAINT permissions_resource_not_blank CHECK (length(trim(resource)) > 0),
    CONSTRAINT permissions_action_not_blank CHECK (length(trim(action)) > 0),
    CONSTRAINT permissions_resource_action_key UNIQUE (resource, action)
);

CREATE UNIQUE INDEX permissions_name_uidx ON permissions (lower(name));

CREATE TRIGGER permissions_set_updated_at
    BEFORE UPDATE ON permissions
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

CREATE TABLE user_roles (
    user_id      UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id      UUID        NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    assigned_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    assigned_by  UUID        REFERENCES users (id) ON DELETE SET NULL,
    PRIMARY KEY (user_id, role_id)
);

CREATE INDEX user_roles_role_id_idx ON user_roles (role_id);

CREATE TABLE role_permissions (
    role_id        UUID        NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    permission_id  UUID        NOT NULL REFERENCES permissions (id) ON DELETE RESTRICT,
    assigned_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (role_id, permission_id)
);

CREATE INDEX role_permissions_permission_id_idx ON role_permissions (permission_id);

COMMENT ON TABLE user_roles IS
    'PUT /api/v1/users/{userId}/roles replaces the rows of one user inside a transaction.';

COMMENT ON TABLE role_permissions IS
    'PUT /api/v1/roles/{roleId}/permissions replaces the rows of one role. A permission still in use cannot be deleted.';

-- USER and ADMIN back the authorization matrix. Custom roles stay deletable.
CREATE FUNCTION protect_system_roles()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.system_role THEN
        IF TG_OP = 'DELETE' THEN
            RAISE EXCEPTION 'system role "%" cannot be deleted', OLD.name
                USING ERRCODE = 'restrict_violation';
        END IF;

        IF NEW.name IS DISTINCT FROM OLD.name THEN
            RAISE EXCEPTION 'system role "%" cannot be renamed', OLD.name
                USING ERRCODE = 'restrict_violation';
        END IF;

        IF NOT NEW.system_role THEN
            RAISE EXCEPTION 'system role "%" cannot be unmarked', OLD.name
                USING ERRCODE = 'restrict_violation';
        END IF;
    END IF;

    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER roles_protect_system
    BEFORE UPDATE OR DELETE ON roles
    FOR EACH ROW
    EXECUTE FUNCTION protect_system_roles();

INSERT INTO roles (id, name, description, system_role)
VALUES
    (
        'a0000000-0000-4000-8000-000000000001',
        'USER',
        'Authenticated end user',
        TRUE
    ),
    (
        'a0000000-0000-4000-8000-000000000002',
        'ADMIN',
        'Identity administrator',
        TRUE
    );

INSERT INTO permissions (id, name, resource, action, description)
VALUES
    ('a0000000-0000-4000-8000-000000000101', 'user:read', 'user', 'read', 'List and view users'),
    ('a0000000-0000-4000-8000-000000000102', 'user:write', 'user', 'write', 'Create, update, and disable users'),
    ('a0000000-0000-4000-8000-000000000103', 'client:read', 'client', 'read', 'List and view OAuth clients'),
    ('a0000000-0000-4000-8000-000000000104', 'client:write', 'client', 'write', 'Register and update OAuth clients'),
    ('a0000000-0000-4000-8000-000000000105', 'role:read', 'role', 'read', 'List and view roles'),
    ('a0000000-0000-4000-8000-000000000106', 'role:write', 'role', 'write', 'Create, update, and assign roles'),
    ('a0000000-0000-4000-8000-000000000107', 'permission:read', 'permission', 'read', 'List and view permissions'),
    ('a0000000-0000-4000-8000-000000000108', 'permission:write', 'permission', 'write', 'Create and update permissions'),
    ('a0000000-0000-4000-8000-000000000109', 'audit:read', 'audit', 'read', 'Read security audit logs'),
    ('a0000000-0000-4000-8000-000000000110', 'session:read', 'session', 'read', 'View sessions for administration'),
    ('a0000000-0000-4000-8000-000000000111', 'session:revoke', 'session', 'revoke', 'Revoke sessions for administration');

INSERT INTO role_permissions (role_id, permission_id)
SELECT 'a0000000-0000-4000-8000-000000000002', id
FROM permissions;
