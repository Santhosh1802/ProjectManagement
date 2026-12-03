-- V19: AI-Native & Vibe-Coding Project Hub

CREATE TABLE IF NOT EXISTS project_ai_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    project_id UUID NOT NULL UNIQUE REFERENCES projects(id) ON DELETE CASCADE,
    vibe_coding_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    primary_agent_tool VARCHAR(60) NOT NULL DEFAULT 'ANTIGRAVITY',
    default_model VARCHAR(100) NOT NULL DEFAULT 'gemini-2.5-pro',
    require_human_review_gate BOOLEAN NOT NULL DEFAULT TRUE,
    require_verification_pass BOOLEAN NOT NULL DEFAULT TRUE,
    monthly_ai_budget_usd NUMERIC(12, 2),
    architecture_context TEXT NOT NULL DEFAULT '',
    coding_constraints TEXT NOT NULL DEFAULT '',
    verification_commands TEXT NOT NULL DEFAULT '',
    updated_by_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_project_ai_configs_workspace
    ON project_ai_configs(workspace_id);

CREATE TABLE IF NOT EXISTS task_ai_specs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    task_id UUID NOT NULL UNIQUE REFERENCES tasks(id) ON DELETE CASCADE,
    prompt_brief TEXT NOT NULL DEFAULT '',
    acceptance_criteria TEXT NOT NULL DEFAULT '',
    target_files TEXT NOT NULL DEFAULT '',
    review_gate_status VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED',
    verified_by_id UUID REFERENCES users(id) ON DELETE SET NULL,
    verified_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_task_ai_specs_project_gate
    ON task_ai_specs(project_id, review_gate_status);

CREATE TABLE IF NOT EXISTS ai_agent_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    triggered_by_id UUID REFERENCES users(id) ON DELETE SET NULL,
    agent_tool VARCHAR(60) NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    prompt_summary VARCHAR(500) NOT NULL,
    files_changed_count INT NOT NULL DEFAULT 0,
    tokens_used BIGINT NOT NULL DEFAULT 0,
    estimated_cost_usd NUMERIC(10, 4) NOT NULL DEFAULT 0,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    linked_pr_url VARCHAR(500),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_agent_runs_task_created
    ON ai_agent_runs(task_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_ai_agent_runs_project_created
    ON ai_agent_runs(project_id, created_at DESC);
