package com.Santhosh1802.ProjectManagement.meetings.dto;

import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingParticipantRole;
import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingParticipantStatus;

import java.time.Instant;
import java.util.UUID;

public record MeetingParticipantResponse(
        UUID id,
        UUID userId,
        String fullName,
        String email,
        String profileImageUrl,
        MeetingParticipantRole role,
        MeetingParticipantStatus status,
        boolean audioMuted,
        boolean videoEnabled,
        boolean screenSharing,
        boolean handRaised,
        Instant joinedAt,
        Instant leftAt
) {}
