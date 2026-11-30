package com.Santhosh1802.ProjectManagement.platform.kafka;

import java.time.Instant;
import java.util.UUID;

/**
 * Serializable Kafka envelope wrapping any DomainEvent published after DB commit.
 */
public record DomainEventEnvelope(
        UUID eventId,
        String eventType,
        Instant occurredAt,
        String aggregateId,
        Object payload
) {
}
