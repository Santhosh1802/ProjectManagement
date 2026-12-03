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
public class ReminderRunResultResponse {
    private UUID workspaceId;
    private int dueSoonCount;
    private int overdueCount;
    private int webhooksDispatched;
    private Instant executedAt;
}
