-- V9: role-based access control and project membership (issue #7, ADR-0027).
--
-- Adds the PROJECT_MANAGER role and a project_members table. A project is accessible to its owner,
-- its explicit members, and administrators (global access). Tasks inherit project access; regular members
-- may modify only tickets they reported.

ALTER TABLE users
    DROP CONSTRAINT chk_users_role;

ALTER TABLE users
    ADD CONSTRAINT chk_users_role CHECK (role IN ('USER', 'PROJECT_MANAGER', 'ADMIN'));

CREATE TABLE project_members (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uq_project_members_project_user UNIQUE (project_id, user_id)
);

CREATE INDEX idx_project_members_user_id ON project_members (user_id);
