package com.Santhosh1802.ProjectManagement.tasks.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Immutable event published when one or more co-assignees are added to a task.
 */
public record TaskCoAssigneesAddedEvent(
        UUID eventId,
        UUID taskId,
        UUID projectId,
        UUID actorId,
        String taskTitle,
        List<UUID> addedAssigneeIds,
        Instant occurredAt
) implements DomainEvent {

    public static TaskCoAssigneesAddedEvent of(
            UUID taskId,
            UUID projectId,
            UUID actorId,
            String taskTitle,
            List<UUID> addedAssigneeIds
    ) {
        return new TaskCoAssigneesAddedEvent(
                UUID.randomUUID(),
                taskId,
                projectId,
                actorId,
                taskTitle,
                addedAssigneeIds != null ? List.copyOf(addedAssigneeIds) : List.of(),
                Instant.now()
        );
    }
}
