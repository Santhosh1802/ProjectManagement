package com.Santhosh1802.ProjectManagement.analytics.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VelocityPointDto {
    private String periodLabel;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private long createdCount;
    private long completedCount;
    private double loggedHours;
}
