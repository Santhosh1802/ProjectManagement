package com.Santhosh1802.ProjectManagement.meetings.dto;

import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record CreateMeetingRequest(
        @NotBlank(message = "Meeting title is required")
        @Size(max = 180, message = "Meeting title must be at most 180 characters")
        String title,

        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description,

        MeetingMode mode,

        UUID projectId,

        UUID chatChannelId,

        UUID whiteboardId,

        Instant scheduledStartAt,

        Instant scheduledEndAt,

        Boolean instant
) {}
