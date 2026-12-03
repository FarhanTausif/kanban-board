-- V3: every project belongs to exactly one user.
--
-- Relationship: users (1) -> projects (0..N). A user may own no projects or
-- many; every project has exactly one owner. Tasks inherit ownership through
-- their project and deliberately get no owner_id of their own.
--
-- The projects table is empty because project creation is not implemented
-- yet, so the column can be NOT NULL immediately. When Spring Security is
-- wired, the authenticated principal supplies the owner; owner-scoped
-- queries and cross-owner 404 behavior are security-phase work (ADR-0015).
--
-- ON DELETE RESTRICT is deliberate: deleting a user must not silently delete
-- projects and their tasks. Projects must be deleted or reassigned first.

ALTER TABLE projects
    ADD COLUMN owner_id UUID NOT NULL,
    ADD CONSTRAINT fk_projects_owner
        FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE RESTRICT;

CREATE INDEX idx_projects_owner_id ON projects (owner_id);
