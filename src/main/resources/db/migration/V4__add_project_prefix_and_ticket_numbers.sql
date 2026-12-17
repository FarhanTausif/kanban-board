-- V4: human-readable ticket keys and project-local numbering (ADR-0020).
--
-- Every project gets an immutable, unique prefix and a counter. Every task gets
-- a ticket_number that is unique within its project; the display key is derived
-- as project_prefix || '-' || ticket_number and is never stored.
--
-- Existing projects receive a deterministic prefix derived from their name,
-- with a numeric suffix on collision. Existing tasks are numbered 1..n per
-- project by creation order, and each counter is set to that maximum.

ALTER TABLE projects
    ADD COLUMN project_prefix VARCHAR(10),
    ADD COLUMN ticket_counter BIGINT NOT NULL DEFAULT 0;

DO $$
DECLARE
    project RECORD;
    base TEXT;
    candidate TEXT;
    suffix INTEGER;
BEGIN
    FOR project IN SELECT id, name FROM projects ORDER BY created_at, id LOOP
        base := upper(regexp_replace(project.name, '[^A-Za-z0-9]', '', 'g'));

        IF base = '' THEN
            base := 'PRJ';
        END IF;

        IF base !~ '^[A-Z]' THEN
            base := 'P' || base;
        END IF;

        -- Leave room for a collision suffix inside the 10-character limit.
        base := substr(base, 1, 6);

        IF length(base) < 2 THEN
            base := base || 'X';
        END IF;

        candidate := base;
        suffix := 1;
        WHILE EXISTS (SELECT 1 FROM projects WHERE project_prefix = candidate) LOOP
            suffix := suffix + 1;
            candidate := substr(base, 1, greatest(1, 10 - length(suffix::text))) || suffix::text;
        END LOOP;

        UPDATE projects SET project_prefix = candidate WHERE id = project.id;
    END LOOP;
END $$;

ALTER TABLE projects
    ALTER COLUMN project_prefix SET NOT NULL,
    ADD CONSTRAINT uq_projects_project_prefix UNIQUE (project_prefix),
    ADD CONSTRAINT chk_project_prefix_format
        CHECK (project_prefix ~ '^[A-Z][A-Z0-9]{1,9}$');

ALTER TABLE tasks
    ADD COLUMN ticket_number BIGINT;

WITH numbered AS (
    SELECT id,
           ROW_NUMBER() OVER (PARTITION BY project_id ORDER BY created_at, id) AS ticket_number
    FROM tasks
)
UPDATE tasks
SET ticket_number = numbered.ticket_number
FROM numbered
WHERE tasks.id = numbered.id;

ALTER TABLE tasks
    ALTER COLUMN ticket_number SET NOT NULL,
    ADD CONSTRAINT uq_tasks_project_ticket_number UNIQUE (project_id, ticket_number),
    ADD CONSTRAINT chk_task_ticket_number CHECK (ticket_number > 0);

UPDATE projects
SET ticket_counter = numbered.max_ticket_number
FROM (
    SELECT project_id, MAX(ticket_number) AS max_ticket_number
    FROM tasks
    GROUP BY project_id
) AS numbered
WHERE projects.id = numbered.project_id;
