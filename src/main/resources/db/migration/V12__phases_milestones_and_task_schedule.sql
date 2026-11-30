-- Phase 21: Project Phases / Sprints, Milestones & Task Schedule Dates

CREATE TABLE IF NOT EXISTS project_phases (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    status VARCHAR(32) NOT NULL DEFAULT 'PLANNED',
    color VARCHAR(32) NOT NULL DEFAULT '#6366f1',
    start_date TIMESTAMPTZ,
    end_date TIMESTAMPTZ,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_by_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_project_phases_project_order
    ON project_phases (project_id, sort_order, start_date, created_at);

ALTER TABLE tasks
    ADD COLUMN IF NOT EXISTS start_date TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS is_milestone BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS phase_id UUID REFERENCES project_phases(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_tasks_phase_id
    ON tasks (phase_id);

CREATE INDEX IF NOT EXISTS idx_tasks_start_due
    ON tasks (project_id, start_date, due_date);
