package com.Santhosh1802.ProjectManagement.timetracking.dto;

import com.Santhosh1802.ProjectManagement.timetracking.entity.BudgetHealthStatus;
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
public class ProjectBudgetSummaryResponse {
    private UUID projectId;
    private BigDecimal budgetAmount;
    private String budgetCurrency;
    private BigDecimal defaultHourlyRate;
    private int budgetAlertThreshold;
    private long totalLoggedMinutes;
    private long billableMinutes;
    private BigDecimal totalLoggedHours;
    private BigDecimal laborCost;
    private BigDecimal expensesTotal;
    private BigDecimal billableExpensesTotal;
    private BigDecimal totalBurn;
    private BigDecimal remainingBudget;
    private Double burnPercent;
    private BudgetHealthStatus healthStatus;
    private List<MemberCapacityUtilizationDto> memberUtilizations;
    private List<ProjectExpenseResponse> expenses;
}
