-- Phase 25: Scheduled Reminders, Cloud File Storage & External Integrations

ALTER TABLE task_attachments
    ADD COLUMN IF NOT EXISTS attachment_type VARCHAR(20) NOT NULL DEFAULT 'FILE',
    ADD COLUMN IF NOT EXISTS storage_provider VARCHAR(32) NOT NULL DEFAULT 'LOCAL',
    ADD COLUMN IF NOT EXISTS external_url VARCHAR(1000),
    ADD COLUMN IF NOT EXISTS external_provider VARCHAR(40);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_task_attachments_type'
    ) THEN
        ALTER TABLE task_attachments
            ADD CONSTRAINT chk_task_attachments_type
            CHECK (attachment_type IN ('FILE', 'EXTERNAL_LINK'));
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS workspace_webhooks (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    provider VARCHAR(32) NOT NULL DEFAULT 'CUSTOM',
    target_url VARCHAR(1000) NOT NULL,
    signing_secret VARCHAR(128) NOT NULL,
    event_types VARCHAR(500) NOT NULL DEFAULT 'TASK_CREATED,TASK_STATUS_CHANGED,TASK_OVERDUE',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_workspace_webhooks_provider
        CHECK (provider IN ('CUSTOM', 'SLACK', 'MICROSOFT_TEAMS'))
);

CREATE INDEX IF NOT EXISTS idx_workspace_webhooks_workspace_active
    ON workspace_webhooks (workspace_id, is_active);

CREATE TABLE IF NOT EXISTS webhook_delivery_logs (
    id UUID PRIMARY KEY,
    webhook_id UUID NOT NULL REFERENCES workspace_webhooks(id) ON DELETE CASCADE,
    event_type VARCHAR(80) NOT NULL,
    status VARCHAR(24) NOT NULL,
    http_status INTEGER,
    response_snippet VARCHAR(500),
    latency_ms INTEGER,
    delivered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_webhook_delivery_logs_status
        CHECK (status IN ('SUCCESS', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_webhook_delivery_logs_webhook_delivered
    ON webhook_delivery_logs (webhook_id, delivered_at DESC);

CREATE TABLE IF NOT EXISTS workspace_reminder_policies (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL UNIQUE REFERENCES workspaces(id) ON DELETE CASCADE,
    due_soon_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    due_soon_hours_before INTEGER NOT NULL DEFAULT 24,
    overdue_escalation_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    daily_digest_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    digest_hour_utc INTEGER NOT NULL DEFAULT 9,
    last_run_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_reminder_policy_bounds
        CHECK (
            due_soon_hours_before >= 1 AND due_soon_hours_before <= 168
            AND digest_hour_utc >= 0 AND digest_hour_utc <= 23
        )
);

CREATE TABLE IF NOT EXISTS calendar_feed_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    workspace_id UUID REFERENCES workspaces(id) ON DELETE SET NULL,
    feed_token VARCHAR(96) NOT NULL UNIQUE,
    include_completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    rotated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
