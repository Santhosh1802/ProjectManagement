package com.Santhosh1802.ProjectManagement.timetracking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MemberCapacityUtilizationDto {
    private UUID userId;
    private String fullName;
    private String email;
    private String projectRole;
    private BigDecimal weeklyCapacityHours;
    private BigDecimal effectiveHourlyRate;
    private long openTaskCount;
    private BigDecimal estimatedOpenHours;
    private long loggedMinutesThisWeek;
    private BigDecimal loggedHoursThisWeek;
    private long totalLoggedMinutes;
    private BigDecimal totalLoggedHours;
    private BigDecimal laborCost;
    private double weeklyUtilizationPercent;
    private boolean overallocated;
}
