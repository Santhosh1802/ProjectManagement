package com.Santhosh1802.ProjectManagement.timetracking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeEntryResponse {
    private UUID id;
    private UUID taskId;
    private String taskTitle;
    private UUID projectId;
    private String projectName;
    private UUID userId;
    private String userFullName;
    private String userEmail;
    private String description;
    private Instant startedAt;
    private Instant endedAt;
    private Integer durationMinutes;
    private boolean billable;
    private BigDecimal hourlyRateSnapshot;
    private BigDecimal billableAmount;
    private boolean running;
    private Instant createdAt;
    private Instant updatedAt;
}
