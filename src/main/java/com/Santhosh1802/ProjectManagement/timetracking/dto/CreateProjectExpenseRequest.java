package com.Santhosh1802.ProjectManagement.timetracking.dto;

import com.Santhosh1802.ProjectManagement.timetracking.entity.ExpenseCategory;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateProjectExpenseRequest {

    @NotBlank(message = "title is required")
    @Size(min = 1, max = 150, message = "title must be between 1 and 150 characters")
    private String title;

    @NotNull(message = "category is required")
    private ExpenseCategory category;

    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.01", message = "amount must be greater than 0")
    @DecimalMax(value = "9999999999.99", message = "amount exceeds maximum allowed limit")
    private BigDecimal amount;

    private LocalDate incurredDate;

    @Size(max = 500, message = "notes must not exceed 500 characters")
    private String notes;

    private Boolean billable = Boolean.TRUE;
}
