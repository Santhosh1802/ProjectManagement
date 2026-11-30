package com.Santhosh1802.ProjectManagement.attachment.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record TaskAttachmentAddedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID attachmentId,
        UUID taskId,
        UUID projectId,
        UUID actorId,
        String fileName
) implements DomainEvent {
    public static TaskAttachmentAddedEvent of(
            UUID attachmentId,
            UUID taskId,
            UUID projectId,
            UUID actorId,
            String fileName
    ) {
        return new TaskAttachmentAddedEvent(
                UUID.randomUUID(),
                Instant.now(),
                attachmentId,
                taskId,
                projectId,
                actorId,
                fileName
        );
    }
}
