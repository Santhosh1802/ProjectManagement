-- V18: Git-Native DevOps Integration (GitHub / GitLab / Bitbucket)

CREATE TABLE IF NOT EXISTS project_git_repositories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    provider VARCHAR(20) NOT NULL,
    repo_full_name VARCHAR(255) NOT NULL,
    repo_url VARCHAR(500) NOT NULL,
    default_branch VARCHAR(120) NOT NULL DEFAULT 'main',
    webhook_secret VARCHAR(128) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_project_git_repo UNIQUE (project_id, provider, repo_full_name)
);

CREATE INDEX IF NOT EXISTS idx_project_git_repos_project_id
    ON project_git_repositories(project_id);

CREATE INDEX IF NOT EXISTS idx_project_git_repos_provider_name
    ON project_git_repositories(provider, repo_full_name);

CREATE TABLE IF NOT EXISTS task_git_links (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    repository_id UUID REFERENCES project_git_repositories(id) ON DELETE SET NULL,
    provider VARCHAR(20) NOT NULL,
    link_type VARCHAR(20) NOT NULL,
    external_id VARCHAR(160) NOT NULL,
    title VARCHAR(300) NOT NULL,
    url VARCHAR(600),
    branch_name VARCHAR(255),
    status VARCHAR(40) NOT NULL DEFAULT 'OPEN',
    author_name VARCHAR(160),
    author_avatar_url VARCHAR(500),
    ci_status VARCHAR(40),
    pr_review_state VARCHAR(40),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_task_git_link UNIQUE (task_id, link_type, external_id)
);

CREATE INDEX IF NOT EXISTS idx_task_git_links_task_id
    ON task_git_links(task_id, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_task_git_links_project_id
    ON task_git_links(project_id);
