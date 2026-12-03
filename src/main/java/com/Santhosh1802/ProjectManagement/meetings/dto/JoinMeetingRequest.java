package com.Santhosh1802.ProjectManagement.meetings.dto;

public record JoinMeetingRequest(
        Boolean audioMuted,
        Boolean videoEnabled
) {}
