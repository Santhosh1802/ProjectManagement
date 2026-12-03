package com.Santhosh1802.ProjectManagement.analytics.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistoricalAnalyticsResponse {
    private UUID projectId;
    private String projectName;
    private int rangeDays;
    private LocalDate rangeStart;
    private LocalDate rangeEnd;
    private List<BurndownPointDto> burndown;
    private List<VelocityPointDto> velocity;
    private CycleTimeSummaryDto cycleTime;
    private List<TimeBudgetReportRowDto> timeBudgetReport;
}
