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
public class BurndownPointDto {
    private LocalDate date;
    private long totalScope;
    private long remainingTasks;
    private long completedTasks;
    private double idealRemaining;
}
