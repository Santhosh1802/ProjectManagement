package com.Santhosh1802.ProjectManagement.tasks.dto.response;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskDependenciesResponse {
    private UUID taskId;
    private boolean isBlocked;
    private List<TaskDependencySummaryDto> blockedBy;
    private List<TaskDependencySummaryDto> blocking;
}
