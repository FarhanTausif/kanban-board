-- V6: drop the legacy global workflow state column (ADR-0019).
--
-- V5 back-filled tasks.state_id from tasks.state and made state_id NOT NULL.
-- Tasks now reference workflow_states exclusively, so the old enum-name column
-- and its check constraint are removed. The index on (project_id, state,
-- position) from V1 is dropped automatically with the column.

ALTER TABLE tasks
    DROP CONSTRAINT chk_task_state,
    DROP COLUMN state;
