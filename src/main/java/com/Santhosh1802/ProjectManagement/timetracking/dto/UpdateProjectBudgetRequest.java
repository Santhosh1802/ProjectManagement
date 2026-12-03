package com.Santhosh1802.ProjectManagement.timetracking.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProjectBudgetRequest {

    @DecimalMin(value = "0.00", message = "budgetAmount cannot be negative")
    @DecimalMax(value = "999999999999.99", message = "budgetAmount exceeds maximum allowed limit")
    private BigDecimal budgetAmount;

    private Boolean clearBudgetAmount;

    @Pattern(regexp = "^[A-Z]{3}$", message = "budgetCurrency must be a 3-letter ISO currency code (e.g. USD, EUR, INR)")
    private String budgetCurrency;

    @DecimalMin(value = "0.00", message = "defaultHourlyRate cannot be negative")
    @DecimalMax(value = "99999999.99", message = "defaultHourlyRate exceeds maximum allowed limit")
    private BigDecimal defaultHourlyRate;

    private Boolean clearDefaultHourlyRate;

    @Min(value = 1, message = "budgetAlertThreshold must be between 1 and 100")
    @Max(value = 100, message = "budgetAlertThreshold must be between 1 and 100")
    private Integer budgetAlertThreshold;
}
