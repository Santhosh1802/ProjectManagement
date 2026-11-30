package com.Santhosh1802.ProjectManagement.tasks.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;
import com.Santhosh1802.ProjectManagement.tasks.entity.DependencyType;

import java.time.Instant;
import java.util.UUID;

public record TaskDependencyCreatedEvent(
        UUID eventId,
        UUID dependencyId,
        UUID projectId,
        UUID taskId,
        String taskTitle,
        UUID dependsOnTaskId,
        String dependsOnTaskTitle,
        DependencyType dependencyType,
        UUID actorId,
        Instant occurredAt
) implements DomainEvent {

    public static TaskDependencyCreatedEvent of(
            UUID dependencyId,
            UUID projectId,
            UUID taskId,
            String taskTitle,
            UUID dependsOnTaskId,
            String dependsOnTaskTitle,
            DependencyType dependencyType,
            UUID actorId
    ) {
        return new TaskDependencyCreatedEvent(
                UUID.randomUUID(),
                dependencyId,
                projectId,
                taskId,
                taskTitle,
                dependsOnTaskId,
                dependsOnTaskTitle,
                dependencyType,
                actorId,
                Instant.now()
        );
    }
}
