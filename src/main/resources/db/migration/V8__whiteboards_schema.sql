-- Phase 17: Collaborative Meeting Whiteboards

CREATE TABLE IF NOT EXISTS whiteboards (
    id UUID PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    project_id UUID REFERENCES projects(id) ON DELETE SET NULL,
    created_by_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    updated_by_id UUID REFERENCES users(id) ON DELETE SET NULL,
    canvas_json TEXT NOT NULL DEFAULT '[]',
    meeting_notes TEXT DEFAULT '',
    version BIGINT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_whiteboards_workspace_id
    ON whiteboards (workspace_id);

CREATE INDEX IF NOT EXISTS idx_whiteboards_project_id
    ON whiteboards (project_id);
