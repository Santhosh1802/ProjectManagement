package com.Santhosh1802.ProjectManagement.meetings.dto;

import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingMode;
import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MeetingResponse(
        UUID id,
        UUID workspaceId,
        UUID projectId,
        String projectName,
        UUID chatChannelId,
        String chatChannelName,
        UUID whiteboardId,
        String whiteboardTitle,
        UUID hostId,
        String hostName,
        String hostEmail,
        String title,
        String description,
        MeetingMode mode,
        MeetingStatus status,
        String joinCode,
        Instant scheduledStartAt,
        Instant scheduledEndAt,
        Instant startedAt,
        Instant endedAt,
        String meetingNotes,
        long activeParticipantCount,
        List<MeetingParticipantResponse> participants,
        IceServerConfigResponse rtcConfig,
        Instant createdAt,
        Instant updatedAt
) {}
