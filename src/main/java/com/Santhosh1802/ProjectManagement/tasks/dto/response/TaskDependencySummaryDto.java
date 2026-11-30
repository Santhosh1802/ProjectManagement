package com.Santhosh1802.ProjectManagement.tasks.dto.response;

import com.Santhosh1802.ProjectManagement.tasks.entity.DependencyType;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskPriority;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskDependencySummaryDto {
    private UUID dependencyId;
    private UUID taskId;
    private String taskTitle;
    private TaskStatus taskStatus;
    private TaskPriority taskPriority;
    private Instant dueDate;
    private DependencyType dependencyType;
    private UUID createdById;
    private String createdByName;
    private Instant createdAt;
}
