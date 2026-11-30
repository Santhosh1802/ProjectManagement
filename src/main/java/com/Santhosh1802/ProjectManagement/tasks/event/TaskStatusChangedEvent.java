package com.Santhosh1802.ProjectManagement.tasks.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Immutable event published when a task's status changes.
 */
public record TaskStatusChangedEvent(
        UUID eventId,
        UUID taskId,
        UUID projectId,
        UUID actorId,
        TaskStatus previousStatus,
        TaskStatus newStatus,
        String previousColumnName,
        String newColumnName,
        Instant occurredAt
) implements DomainEvent {

    public TaskStatusChangedEvent(
            UUID eventId,
            UUID taskId,
            UUID projectId,
            UUID actorId,
            TaskStatus previousStatus,
            TaskStatus newStatus,
            Instant occurredAt
    ) {
        this(eventId, taskId, projectId, actorId, previousStatus, newStatus, null, null, occurredAt);
    }

    public static TaskStatusChangedEvent of(
            UUID taskId,
            UUID projectId,
            UUID actorId,
            TaskStatus previousStatus,
            TaskStatus newStatus
    ) {
        return of(taskId, projectId, actorId, previousStatus, newStatus, null, null);
    }

    public static TaskStatusChangedEvent of(
            UUID taskId,
            UUID projectId,
            UUID actorId,
            TaskStatus previousStatus,
            TaskStatus newStatus,
            String previousColumnName,
            String newColumnName
    ) {
        return new TaskStatusChangedEvent(
                UUID.randomUUID(),
                taskId,
                projectId,
                actorId,
                previousStatus,
                newStatus,
                previousColumnName,
                newColumnName,
                Instant.now()
        );
    }
}
