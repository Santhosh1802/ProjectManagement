package com.Santhosh1802.ProjectManagement.timetracking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskTimeSummaryResponse {
    private UUID taskId;
    private BigDecimal estimatedHours;
    private long loggedMinutes;
    private long billableMinutes;
    private BigDecimal loggedHours;
    private Double progressPercent;
    private boolean overrun;
    private List<TimeEntryResponse> entries;
}
