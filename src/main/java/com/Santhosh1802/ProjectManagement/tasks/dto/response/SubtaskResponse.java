package com.Santhosh1802.ProjectManagement.tasks.dto.response;

import java.time.Instant;
import java.util.UUID;

public record SubtaskResponse(
        UUID id,
        UUID taskId,
        String title,
        boolean completed,
        int sortOrder,
        SubtaskAssigneeDto assignedTo,
        Instant dueDate,
        Instant completedAt,
        UUID createdById,
        Instant createdAt,
        Instant updatedAt
) {
}
