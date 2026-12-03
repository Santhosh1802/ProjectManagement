-- Phase 23: Time Tracking, Resource Capacity & Project Budgets

ALTER TABLE tasks
    ADD COLUMN IF NOT EXISTS estimated_hours NUMERIC(8, 2);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_tasks_estimated_hours_bounds'
    ) THEN
        ALTER TABLE tasks
            ADD CONSTRAINT chk_tasks_estimated_hours_bounds
            CHECK (estimated_hours IS NULL OR (estimated_hours >= 0 AND estimated_hours <= 10000));
    END IF;
END $$;

ALTER TABLE project_members
    ADD COLUMN IF NOT EXISTS weekly_capacity_hours NUMERIC(5, 2) NOT NULL DEFAULT 40.00,
    ADD COLUMN IF NOT EXISTS hourly_rate NUMERIC(10, 2);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_project_members_capacity_bounds'
    ) THEN
        ALTER TABLE project_members
            ADD CONSTRAINT chk_project_members_capacity_bounds
            CHECK (weekly_capacity_hours >= 0 AND weekly_capacity_hours <= 168);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_project_members_hourly_rate_non_negative'
    ) THEN
        ALTER TABLE project_members
            ADD CONSTRAINT chk_project_members_hourly_rate_non_negative
            CHECK (hourly_rate IS NULL OR hourly_rate >= 0);
    END IF;
END $$;

ALTER TABLE projects
    ADD COLUMN IF NOT EXISTS budget_amount NUMERIC(14, 2),
    ADD COLUMN IF NOT EXISTS budget_currency VARCHAR(8) NOT NULL DEFAULT 'USD',
    ADD COLUMN IF NOT EXISTS default_hourly_rate NUMERIC(10, 2),
    ADD COLUMN IF NOT EXISTS budget_alert_threshold INTEGER NOT NULL DEFAULT 80;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_projects_budget_bounds'
    ) THEN
        ALTER TABLE projects
            ADD CONSTRAINT chk_projects_budget_bounds
            CHECK (
                (budget_amount IS NULL OR budget_amount >= 0)
                AND (default_hourly_rate IS NULL OR default_hourly_rate >= 0)
                AND (budget_alert_threshold >= 1 AND budget_alert_threshold <= 100)
            );
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS time_entries (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    description VARCHAR(500),
    started_at TIMESTAMPTZ NOT NULL,
    ended_at TIMESTAMPTZ,
    duration_minutes INTEGER,
    is_billable BOOLEAN NOT NULL DEFAULT TRUE,
    hourly_rate_snapshot NUMERIC(10, 2),
    is_running BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_time_entries_duration_valid
        CHECK (is_running = TRUE OR (duration_minutes IS NOT NULL AND duration_minutes >= 1 AND duration_minutes <= 1440)),
    CONSTRAINT chk_time_entries_rate_non_negative
        CHECK (hourly_rate_snapshot IS NULL OR hourly_rate_snapshot >= 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_time_entries_one_running_per_user
    ON time_entries (user_id)
    WHERE is_running = TRUE;

CREATE INDEX IF NOT EXISTS idx_time_entries_project_started
    ON time_entries (project_id, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_time_entries_user_started
    ON time_entries (user_id, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_time_entries_task_started
    ON time_entries (task_id, started_at DESC);

CREATE TABLE IF NOT EXISTS project_expenses (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    title VARCHAR(150) NOT NULL,
    category VARCHAR(40) NOT NULL DEFAULT 'SOFTWARE',
    amount NUMERIC(12, 2) NOT NULL,
    incurred_date DATE NOT NULL DEFAULT CURRENT_DATE,
    notes VARCHAR(500),
    is_billable BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_project_expenses_amount_positive
        CHECK (amount > 0),
    CONSTRAINT chk_project_expenses_category
        CHECK (category IN ('SOFTWARE', 'INFRASTRUCTURE', 'CONTRACTOR', 'TRAVEL', 'HARDWARE', 'OTHER'))
);

CREATE INDEX IF NOT EXISTS idx_project_expenses_project_date
    ON project_expenses (project_id, incurred_date DESC, created_at DESC);
