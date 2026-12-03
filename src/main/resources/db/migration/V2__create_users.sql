-- V2: application users for the future Spring Security layer.
--
-- The MVP still runs as a single unauthenticated user. This table is
-- groundwork so enabling Spring Security later does not require replacing
-- or back-filling an already-populated schema.
--
-- The table is named `users`, not `user`, because USER is a reserved keyword
-- in PostgreSQL and would need quoting everywhere.
--
-- Projects and tasks are deliberately NOT owned by a user yet. Multi-user
-- ownership changes routing, scoping, and every query, so it needs its own
-- migration and ADR once that behavior is defined.

CREATE TABLE users (
    id UUID PRIMARY KEY,
    username VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'USER',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT chk_users_username_not_blank CHECK (btrim(username) <> ''),
    CONSTRAINT chk_users_password_hash_not_blank CHECK (btrim(password_hash) <> ''),
    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN'))
);
