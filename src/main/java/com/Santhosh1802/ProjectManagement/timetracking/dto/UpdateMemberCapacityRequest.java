package com.Santhosh1802.ProjectManagement.timetracking.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateMemberCapacityRequest {

    @NotNull(message = "weeklyCapacityHours is required")
    @DecimalMin(value = "0.00", message = "weeklyCapacityHours cannot be negative")
    @DecimalMax(value = "168.00", message = "weeklyCapacityHours cannot exceed 168 hours per week")
    private BigDecimal weeklyCapacityHours;

    @DecimalMin(value = "0.00", message = "hourlyRate cannot be negative")
    @DecimalMax(value = "99999999.99", message = "hourlyRate exceeds maximum allowed limit")
    private BigDecimal hourlyRate;

    private Boolean clearHourlyRate;
}
