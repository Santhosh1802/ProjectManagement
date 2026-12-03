package com.Santhosh1802.ProjectManagement.meetings.media;

import com.Santhosh1802.ProjectManagement.meetings.dto.IceServerConfigResponse;

import java.util.UUID;

/**
 * Pluggable RTC media/signaling configuration provider.
 * Supports P2P WebRTC mesh with configurable STUN/TURN servers as well as
 * external SFU providers (e.g., LiveKit / Metered) via environment variables.
 */
public interface RtcMediaProvider {
    IceServerConfigResponse resolveConfig(UUID meetingId);
}
