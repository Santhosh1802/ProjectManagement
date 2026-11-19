-- Phase 18b: One-to-One Direct Messages in Team Chat

ALTER TABLE chat_channels
    ADD COLUMN IF NOT EXISTS channel_type VARCHAR(20) NOT NULL DEFAULT 'GROUP',
    ADD COLUMN IF NOT EXISTS direct_user_id UUID REFERENCES users(id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_chat_channels_direct_user_id
    ON chat_channels (direct_user_id);
