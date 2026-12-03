package com.Santhosh1802.ProjectManagement.timetracking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimesheetResponse {
    private LocalDate weekStart;
    private LocalDate weekEnd;
    private UUID userId;
    private String userFullName;
    private long totalMinutes;
    private long billableMinutes;
    private BigDecimal totalHours;
    private BigDecimal billableAmount;
    private Map<String, Long> dailyMinutes;
    private List<TimeEntryResponse> entries;
}
