package com.Santhosh1802.ProjectManagement.workflow.column.dto;

import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowColumnResponse {
    private UUID id;
    private UUID projectId;
    private String name;
    private String description;
    private TaskStatus statusCategory;
    private String color;
    private Integer wipLimit;
    private boolean enforceWipLimit;
    private boolean archived;
    private boolean systemDefault;
    private int sortOrder;
    private long taskCount;
    private boolean atWipLimit;
    private boolean wipExceeded;
    private UUID createdById;
    private Instant createdAt;
    private Instant updatedAt;
}
