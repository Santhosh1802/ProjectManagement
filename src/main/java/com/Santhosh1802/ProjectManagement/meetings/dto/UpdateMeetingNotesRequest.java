package com.Santhosh1802.ProjectManagement.meetings.dto;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateMeetingNotesRequest(
        @Size(max = 50000, message = "Meeting notes must be at most 50,000 characters")
        String meetingNotes,
        UUID whiteboardId
) {}
