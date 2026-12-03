package com.Santhosh1802.ProjectManagement.meetings.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Real-time signaling & call-state message relayed over /topic/meetings/{meetingId}.
 * Types: OFFER, ANSWER, ICE_CANDIDATE, PARTICIPANT_JOINED, PARTICIPANT_LEFT,
 * STATE_UPDATE, HOST_MUTE, MEETING_ENDED, NOTES_UPDATED, REACTION.
 */
public record MeetingSignalMessage(
        String type,
        UUID meetingId,
        UUID senderUserId,
        String senderName,
        UUID targetUserId,
        Map<String, Object> sdp,
        Map<String, Object> candidate,
        Map<String, Object> payload,
        Instant timestamp
) {}
