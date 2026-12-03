package com.Santhosh1802.ProjectManagement.meetings.dto;

public record UpdateParticipantStateRequest(
        Boolean audioMuted,
        Boolean videoEnabled,
        Boolean screenSharing,
        Boolean handRaised
) {}
