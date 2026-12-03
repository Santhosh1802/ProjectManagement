package com.Santhosh1802.ProjectManagement.analytics.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BottleneckItemDto {
    private UUID taskId;
    private String title;
    private String taskStatus;
    private String taskPriority;
    private String assignedToName;
    private double ageHours;
    private boolean overdue;
}
