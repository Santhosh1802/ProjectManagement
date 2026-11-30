package com.Santhosh1802.ProjectManagement.whiteboard.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record WhiteboardUpdatedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID whiteboardId,
        UUID workspaceId,
        UUID actorId,
        long version
) implements DomainEvent {
    public static WhiteboardUpdatedEvent of(
            UUID whiteboardId,
            UUID workspaceId,
            UUID actorId,
            long version
    ) {
        return new WhiteboardUpdatedEvent(
                UUID.randomUUID(),
                Instant.now(),
                whiteboardId,
                workspaceId,
                actorId,
                version
        );
    }
}
