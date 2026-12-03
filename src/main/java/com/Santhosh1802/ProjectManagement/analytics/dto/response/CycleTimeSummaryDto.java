package com.Santhosh1802.ProjectManagement.analytics.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CycleTimeSummaryDto {
    private double avgCycleTimeHours;
    private double medianCycleTimeHours;
    private double avgLeadTimeHours;
    private long sampleSize;
    private Map<String, Double> avgCycleTimeByPriority;
    private List<BottleneckItemDto> slowestTasks;
}
