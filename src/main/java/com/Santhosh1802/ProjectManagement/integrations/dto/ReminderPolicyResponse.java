package com.Santhosh1802.ProjectManagement.integrations.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReminderPolicyResponse {
    private UUID workspaceId;
    private boolean dueSoonEnabled;
    private int dueSoonHoursBefore;
    private boolean overdueEscalationEnabled;
    private boolean dailyDigestEnabled;
    private int digestHourUtc;
    private Instant lastRunAt;
    private Instant updatedAt;
}
