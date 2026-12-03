package com.Santhosh1802.ProjectManagement.timetracking.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProjectBudgetUpdatedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID projectId,
        UUID actorId,
        BigDecimal budgetAmount,
        String budgetCurrency,
        int alertThreshold
) implements DomainEvent {

    public static ProjectBudgetUpdatedEvent of(
            UUID projectId,
            UUID actorId,
            BigDecimal budgetAmount,
            String budgetCurrency,
            int alertThreshold
    ) {
        return new ProjectBudgetUpdatedEvent(
                UUID.randomUUID(),
                Instant.now(),
                projectId,
                actorId,
                budgetAmount,
                budgetCurrency,
                alertThreshold
        );
    }
}
