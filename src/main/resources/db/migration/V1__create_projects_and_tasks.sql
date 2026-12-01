-- V1: projects and their tasks.
--
-- ON DELETE RESTRICT is deliberate: deletion is explicit in the application
-- (tasks first, then the project) so plain SQL cannot silently wipe a board.
-- No UNIQUE (project_id, state, position): append-to-end plus future reordering
-- tolerates gaps. State and priority are stored as enum names, never ordinals.

CREATE TABLE projects (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_project_name_not_blank CHECK (btrim(name) <> '')
);

CREATE TABLE tasks (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    state VARCHAR(30) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    position INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_tasks_project
        FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE RESTRICT,
    CONSTRAINT chk_task_title_not_blank CHECK (btrim(title) <> ''),
    CONSTRAINT chk_task_state
        CHECK (state IN ('BACKLOG', 'IN_PROGRESS', 'REVIEW', 'DONE')),
    CONSTRAINT chk_task_priority
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT chk_task_position CHECK (position >= 0)
);

CREATE INDEX idx_tasks_project_state_position
    ON tasks (project_id, state, position);
