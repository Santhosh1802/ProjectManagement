package com.Santhosh1802.ProjectManagement.timetracking.event;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;
import com.Santhosh1802.ProjectManagement.timetracking.entity.ExpenseCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProjectExpenseLoggedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID expenseId,
        UUID projectId,
        UUID actorId,
        String title,
        ExpenseCategory category,
        BigDecimal amount,
        String currency
) implements DomainEvent {

    public static ProjectExpenseLoggedEvent of(
            UUID expenseId,
            UUID projectId,
            UUID actorId,
            String title,
            ExpenseCategory category,
            BigDecimal amount,
            String currency
    ) {
        return new ProjectExpenseLoggedEvent(
                UUID.randomUUID(),
                Instant.now(),
                expenseId,
                projectId,
                actorId,
                title,
                category,
                amount,
                currency
        );
    }
}
