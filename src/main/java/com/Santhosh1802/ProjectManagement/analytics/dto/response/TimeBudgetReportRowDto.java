package com.Santhosh1802.ProjectManagement.analytics.dto.response;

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
public class TimeBudgetReportRowDto {
    private UUID projectId;
    private String projectName;
    private String projectStatus;
    private double loggedHours;
    private double billableHours;
    private BigDecimal budgetAmount;
    private String budgetCurrency;
    private BigDecimal totalBurn;
    private Double burnPercent;
    private String healthStatus;
}
