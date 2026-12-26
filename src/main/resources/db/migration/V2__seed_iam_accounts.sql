-- Local-only SPIKE-02 fixtures. Plaintext values below are for local work only.
-- Store only Argon2id hashes. Do not reuse these passwords outside this laptop.
--
-- alice    / alice local passphrase    / USER  / ACTIVE
-- admin    / admin local passphrase    / ADMIN / ACTIVE
-- locked   / locked local passphrase   / USER  / LOCKED
-- disabled / disabled local passphrase / USER  / DISABLED
--
-- Argon2id parameters: m=19456 KiB, t=2, p=1. Hashes use the {argon2} prefix.

INSERT INTO roles (id, name, description) VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'USER', 'Standard user'),
    ('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'ADMIN', 'Administrator');

INSERT INTO permissions (id, code, description) VALUES
    ('cccccccc-cccc-4ccc-8ccc-cccccccccccc', 'orders.read', 'Read orders'),
    ('dddddddd-dddd-4ddd-8ddd-dddddddddddd', 'orders.write', 'Mutate orders');

INSERT INTO role_permissions (role_id, permission_id) VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'cccccccc-cccc-4ccc-8ccc-cccccccccccc'),
    ('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'cccccccc-cccc-4ccc-8ccc-cccccccccccc'),
    ('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'dddddddd-dddd-4ddd-8ddd-dddddddddddd');

INSERT INTO users (id, username, email, password_hash, status) VALUES
    (
        '11111111-1111-4111-8111-111111111111',
        'alice',
        'alice@example.test',
        '{argon2}$argon2id$v=19$m=19456,t=2,p=1$/OVswnJgEeG2t+1saA5hdg$fOUaEqLPX6LzkF8uEZd8+K/HioqtkkEj0uR2/Nn/7H0',
        'ACTIVE'
    ),
    (
        '22222222-2222-4222-8222-222222222222',
        'admin',
        'admin@example.test',
        '{argon2}$argon2id$v=19$m=19456,t=2,p=1$DaxXXwO0dIw/bV9pNAw9Og$de05Swq0ijij1LBiYkI7IcSytahO1mxKkA8Z4M/hzak',
        'ACTIVE'
    ),
    (
        '33333333-3333-4333-8333-333333333333',
        'locked',
        'locked@example.test',
        '{argon2}$argon2id$v=19$m=19456,t=2,p=1$B+GDIUAJ2P30PNXQhJkvpg$WOmnTn1x9lzNE86eM2UDQdTVhiv/fOB4lRPW9SCMbok',
        'LOCKED'
    ),
    (
        '44444444-4444-4444-8444-444444444444',
        'disabled',
        'disabled@example.test',
        '{argon2}$argon2id$v=19$m=19456,t=2,p=1$CcWDuPC1F4OfUTye0i9BNg$zMAH0dNdCxIXlsGBaqTBvQbWyimGey7wz1h1MkOzIE4',
        'DISABLED'
    );

INSERT INTO user_roles (user_id, role_id) VALUES
    ('11111111-1111-4111-8111-111111111111', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'),
    ('22222222-2222-4222-8222-222222222222', 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'),
    ('33333333-3333-4333-8333-333333333333', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'),
    ('44444444-4444-4444-8444-444444444444', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa');
