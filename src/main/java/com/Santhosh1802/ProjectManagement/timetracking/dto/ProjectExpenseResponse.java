package com.Santhosh1802.ProjectManagement.timetracking.dto;

import com.Santhosh1802.ProjectManagement.timetracking.entity.ExpenseCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectExpenseResponse {
    private UUID id;
    private UUID projectId;
    private String title;
    private ExpenseCategory category;
    private BigDecimal amount;
    private LocalDate incurredDate;
    private String notes;
    private boolean billable;
    private UUID createdById;
    private String createdByName;
    private Instant createdAt;
}
