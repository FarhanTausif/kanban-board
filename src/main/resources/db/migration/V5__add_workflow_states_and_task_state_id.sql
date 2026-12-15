-- V5: per-project workflow states, expand phase (ADR-0019).
--
-- Creates workflow_states, back-fills the seven predefined states for every
-- existing project, and adds tasks.state_id with a back-fill from the legacy
-- enum name. The legacy tasks.state column and its check stay until V6, so
-- this migration is expand-only: old and new readers can both run.
--
-- V1-V4 are never edited.

CREATE TABLE workflow_states (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    name VARCHAR(80) NOT NULL,
    position INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_workflow_states_project
        FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE RESTRICT,
    CONSTRAINT chk_workflow_state_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT chk_workflow_state_position CHECK (position >= 0)
);

-- State names are unique per project, case-insensitively.
CREATE UNIQUE INDEX uq_workflow_states_project_name
    ON workflow_states (project_id, lower(name));

CREATE INDEX idx_workflow_states_project_position
    ON workflow_states (project_id, position);

-- Every existing project receives the same seven ordered columns.
INSERT INTO workflow_states (id, project_id, name, position, created_at, updated_at)
SELECT gen_random_uuid(), p.id, s.name, s.position, now(), now()
FROM projects p
CROSS JOIN (VALUES
    ('Backlog', 0),
    ('To Do', 1),
    ('In Progress', 2),
    ('Review', 3),
    ('Verification', 4),
    ('Blocked', 5),
    ('Done', 6)
) AS s(name, position);

ALTER TABLE tasks
    ADD COLUMN state_id UUID;

-- Map the four legacy enum names onto their predefined states. A legacy value
-- without a matching row leaves state_id NULL and makes SET NOT NULL fail
-- loudly instead of silently losing a task.
UPDATE tasks t
SET state_id = ws.id
FROM workflow_states ws
WHERE ws.project_id = t.project_id
  AND ws.name = CASE t.state
      WHEN 'BACKLOG' THEN 'Backlog'
      WHEN 'IN_PROGRESS' THEN 'In Progress'
      WHEN 'REVIEW' THEN 'Review'
      WHEN 'DONE' THEN 'Done'
  END;

ALTER TABLE tasks
    ALTER COLUMN state_id SET NOT NULL,
    ADD CONSTRAINT fk_tasks_state
        FOREIGN KEY (state_id) REFERENCES workflow_states (id) ON DELETE RESTRICT;

CREATE INDEX idx_tasks_project_state_id_position
    ON tasks (project_id, state_id, position);
