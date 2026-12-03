-- V17: Built-in Meetings & Calls (Audio-Only, Audio+Video & Screen Sharing)

CREATE TABLE IF NOT EXISTS meetings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id UUID NOT NULL REFERENCES workspaces(id) ON DELETE CASCADE,
    project_id UUID REFERENCES projects(id) ON DELETE SET NULL,
    chat_channel_id UUID REFERENCES chat_channels(id) ON DELETE SET NULL,
    whiteboard_id UUID REFERENCES whiteboards(id) ON DELETE SET NULL,
    host_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(180) NOT NULL,
    description TEXT,
    mode VARCHAR(20) NOT NULL DEFAULT 'VIDEO',
    status VARCHAR(20) NOT NULL DEFAULT 'LIVE',
    join_code VARCHAR(32) NOT NULL UNIQUE,
    scheduled_start_at TIMESTAMPTZ,
    scheduled_end_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    meeting_notes TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_meetings_workspace_status
    ON meetings(workspace_id, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_meetings_project_id
    ON meetings(project_id);

CREATE INDEX IF NOT EXISTS idx_meetings_chat_channel_id
    ON meetings(chat_channel_id);

CREATE INDEX IF NOT EXISTS idx_meetings_scheduled_start
    ON meetings(workspace_id, scheduled_start_at);

CREATE TABLE IF NOT EXISTS meeting_participants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    meeting_id UUID NOT NULL REFERENCES meetings(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL DEFAULT 'PARTICIPANT',
    status VARCHAR(20) NOT NULL DEFAULT 'JOINED',
    audio_muted BOOLEAN NOT NULL DEFAULT FALSE,
    video_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    screen_sharing BOOLEAN NOT NULL DEFAULT FALSE,
    hand_raised BOOLEAN NOT NULL DEFAULT FALSE,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    left_at TIMESTAMPTZ,
    CONSTRAINT uq_meeting_participants_meeting_user UNIQUE (meeting_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_meeting_participants_meeting_status
    ON meeting_participants(meeting_id, status);

CREATE INDEX IF NOT EXISTS idx_meeting_participants_user_id
    ON meeting_participants(user_id);
