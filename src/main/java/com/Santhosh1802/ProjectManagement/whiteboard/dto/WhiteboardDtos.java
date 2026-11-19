package com.Santhosh1802.ProjectManagement.whiteboard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class WhiteboardDtos {

    private WhiteboardDtos() {
    }

    public record CreateWhiteboardRequest(
            @NotBlank(message = "Whiteboard title is required")
            @Size(max = 180, message = "Title must be at most 180 characters")
            String title,
            UUID projectId,
            String canvasJson,
            String meetingNotes
    ) {
    }

    public record UpdateWhiteboardRequest(
            @NotBlank(message = "Whiteboard title is required")
            @Size(max = 180, message = "Title must be at most 180 characters")
            String title,
            String canvasJson,
            String meetingNotes,
            UUID projectId,
            Boolean workspaceWide
    ) {
    }

    public record WhiteboardResponse(
            UUID id,
            String title,
            UUID workspaceId,
            UUID projectId,
            String projectName,
            UUID createdById,
            String createdByName,
            String updatedByName,
            String canvasJson,
            String meetingNotes,
            long version,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
