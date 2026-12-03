package com.Santhosh1802.ProjectManagement.timetracking.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record TimeLoggedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID entryId,
        UUID taskId,
        UUID projectId,
        UUID actorId,
        String taskTitle,
        int durationMinutes,
        boolean billable
) implements DomainEvent {

    public static TimeLoggedEvent of(
            UUID entryId,
            UUID taskId,
            UUID projectId,
            UUID actorId,
            String taskTitle,
            int durationMinutes,
            boolean billable
    ) {
        return new TimeLoggedEvent(
                UUID.randomUUID(),
                Instant.now(),
                entryId,
                taskId,
                projectId,
                actorId,
                taskTitle,
                durationMinutes,
                billable
        );
    }
}
