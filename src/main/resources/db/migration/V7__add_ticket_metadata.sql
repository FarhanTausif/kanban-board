-- V7: ticket type, story points, and read-only user references (ADR-0021).
--
-- Every existing task becomes type TASK and is reported by its project's owner.
-- Assignee and tester are optional and may be cleared on update; reporter is
-- required and immutable through the application. The user columns are UUID
-- foreign keys with ON DELETE RESTRICT, matching the project_id/state_id style.

ALTER TABLE tasks
    ADD COLUMN type VARCHAR(20) NOT NULL DEFAULT 'TASK',
    ADD COLUMN story_points INTEGER,
    ADD COLUMN assignee_id UUID,
    ADD COLUMN reporter_id UUID,
    ADD COLUMN tester_id UUID,
    ADD CONSTRAINT chk_task_type
        CHECK (type IN ('EPIC', 'STORY', 'TASK', 'BUG', 'ENHANCEMENT', 'SUB_TASK')),
    ADD CONSTRAINT chk_task_story_points
        CHECK (story_points IS NULL OR story_points >= 0);

-- Existing tickets were created before reporter selection existed; the project
-- owner is the single configured local user until Spring Security lands.
UPDATE tasks t
SET reporter_id = p.owner_id
FROM projects p
WHERE p.id = t.project_id;

ALTER TABLE tasks
    ALTER COLUMN reporter_id SET NOT NULL,
    ADD CONSTRAINT fk_tasks_assignee
        FOREIGN KEY (assignee_id) REFERENCES users (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_tasks_reporter
        FOREIGN KEY (reporter_id) REFERENCES users (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_tasks_tester
        FOREIGN KEY (tester_id) REFERENCES users (id) ON DELETE RESTRICT;

CREATE INDEX idx_tasks_assignee_id ON tasks (assignee_id);
CREATE INDEX idx_tasks_reporter_id ON tasks (reporter_id);
CREATE INDEX idx_tasks_tester_id ON tasks (tester_id);
