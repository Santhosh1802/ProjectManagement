package com.Santhosh1802.ProjectManagement.tasks.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable event published when a task subtask completion state is toggled.
 */
public record TaskSubtaskToggledEvent(
        UUID eventId,
        UUID subtaskId,
        UUID taskId,
        UUID projectId,
        UUID actorId,
        String subtaskTitle,
        boolean completed,
        Instant occurredAt
) implements DomainEvent {

    public static TaskSubtaskToggledEvent of(
            UUID subtaskId,
            UUID taskId,
            UUID projectId,
            UUID actorId,
            String subtaskTitle,
            boolean completed
    ) {
        return new TaskSubtaskToggledEvent(
                UUID.randomUUID(),
                subtaskId,
                taskId,
                projectId,
                actorId,
                subtaskTitle,
                completed,
                Instant.now()
        );
    }
}
