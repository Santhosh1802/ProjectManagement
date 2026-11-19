-- Phase 20: Task Subtasks / Checklists & Multi-Assignee Support

CREATE TABLE IF NOT EXISTS task_subtasks (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    assigned_to_id UUID REFERENCES users(id) ON DELETE SET NULL,
    due_date TIMESTAMPTZ,
    created_by_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_task_subtasks_task_order
    ON task_subtasks (task_id, sort_order, created_at);

CREATE INDEX IF NOT EXISTS idx_task_subtasks_assigned_to
    ON task_subtasks (assigned_to_id);

CREATE TABLE IF NOT EXISTS task_assignees (
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    PRIMARY KEY (task_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_task_assignees_user_id
    ON task_assignees (user_id);

-- Backfill existing primary task assignees into task_assignees
INSERT INTO task_assignees (task_id, user_id)
SELECT id, assigned_to_id
FROM tasks
WHERE assigned_to_id IS NOT NULL
ON CONFLICT DO NOTHING;
