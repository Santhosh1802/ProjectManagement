package com.Santhosh1802.ProjectManagement.projects.phase.dto.response;

import com.Santhosh1802.ProjectManagement.projects.phase.entity.PhaseStatus;

import java.time.Instant;
import java.util.UUID;

public record ProjectPhaseResponse(
        UUID id,
        UUID projectId,
        String name,
        String description,
        PhaseStatus status,
        String color,
        Instant startDate,
        Instant endDate,
        int sortOrder,
        UUID createdById,
        long taskCount,
        long completedTaskCount,
        Instant createdAt,
        Instant updatedAt
) {
}
