-- Phase 24: Historical Analytics (Burndown / Velocity / Cycle Time) & Metric Snapshots

ALTER TABLE tasks
    ADD COLUMN IF NOT EXISTS started_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS completed_at TIMESTAMPTZ;

UPDATE tasks
SET started_at = created_at
WHERE task_status IN ('IN_PROGRESS', 'DONE')
  AND started_at IS NULL;

UPDATE tasks
SET completed_at = updated_at
WHERE task_status = 'DONE'
  AND completed_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_tasks_project_created_at
    ON tasks (project_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_tasks_project_completed_at
    ON tasks (project_id, completed_at DESC);

CREATE TABLE IF NOT EXISTS project_metric_snapshots (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    snapshot_date DATE NOT NULL,
    total_tasks INTEGER NOT NULL DEFAULT 0,
    todo_tasks INTEGER NOT NULL DEFAULT 0,
    in_progress_tasks INTEGER NOT NULL DEFAULT 0,
    done_tasks INTEGER NOT NULL DEFAULT 0,
    cancelled_tasks INTEGER NOT NULL DEFAULT 0,
    overdue_tasks INTEGER NOT NULL DEFAULT 0,
    logged_minutes BIGINT NOT NULL DEFAULT 0,
    total_burn NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_project_metric_snapshots_project_date UNIQUE (project_id, snapshot_date)
);

CREATE INDEX IF NOT EXISTS idx_project_metric_snapshots_project_date
    ON project_metric_snapshots (project_id, snapshot_date DESC);
