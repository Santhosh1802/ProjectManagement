-- Phase 22: Custom Workflows & Configurable Kanban Columns (WIP Limits)

CREATE TABLE IF NOT EXISTS project_workflow_columns (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(300),
    status_category VARCHAR(32) NOT NULL DEFAULT 'TODO',
    color VARCHAR(32) NOT NULL DEFAULT '#64748b',
    wip_limit INTEGER,
    enforce_wip_limit BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    is_system_default BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_by_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_workflow_column_wip_positive
        CHECK (wip_limit IS NULL OR (wip_limit >= 1 AND wip_limit <= 500)),
    CONSTRAINT chk_workflow_column_category
        CHECK (status_category IN ('TODO', 'IN_PROGRESS', 'DONE', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_workflow_columns_project_order
    ON project_workflow_columns (project_id, is_archived, sort_order, created_at);

ALTER TABLE tasks
    ADD COLUMN IF NOT EXISTS workflow_column_id UUID REFERENCES project_workflow_columns(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_tasks_workflow_column_id
    ON tasks (workflow_column_id);
