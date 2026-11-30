package com.Santhosh1802.ProjectManagement.comment.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record CommentMentionedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID commentId,
        UUID taskId,
        UUID projectId,
        UUID authorId,
        Set<String> mentionedEmails
) implements DomainEvent {
    public static CommentMentionedEvent of(
            UUID commentId,
            UUID taskId,
            UUID projectId,
            UUID authorId,
            Set<String> mentionedEmails
    ) {
        return new CommentMentionedEvent(
                UUID.randomUUID(),
                Instant.now(),
                commentId,
                taskId,
                projectId,
                authorId,
                mentionedEmails
        );
    }
}
