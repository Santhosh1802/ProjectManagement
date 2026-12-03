package com.Santhosh1802.ProjectManagement.tasks.dto.request;

import com.Santhosh1802.ProjectManagement.tasks.entity.TaskPriority;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
public class CreateTaskRequest {

    @NotBlank(message = "title is required")
    @Size(min = 1, max = 100, message = "title should be of length between 1 and 100 characters")
    private String title;

    @NotBlank(message = "description is required")
    @Size(min = 10, max = 300, message = "description should be of length between 10 and 300 characters")
    private String description;

    @NotNull(message = "taskStatus is required")
    @Enumerated(EnumType.STRING)
    private TaskStatus taskStatus;

    @NotNull(message = "taskPriority is required")
    @Enumerated(EnumType.STRING)
    private TaskPriority taskPriority;

    private Instant startDate;

    @NotNull(message = "dueDate is required")
    private Instant dueDate;

    private Boolean milestone;

    @DecimalMin(value = "0.00", message = "estimatedHours cannot be negative")
    @DecimalMax(value = "10000.00", message = "estimatedHours cannot exceed 10000 hours")
    private BigDecimal estimatedHours;

    private UUID phaseId;

    private UUID workflowColumnId;

    @NotNull(message = "project id is required")
    private UUID projectId;

    @NotNull(message = "assigned to id is required")
    private UUID assignedToId;

    private List<UUID> assigneeIds;

    public CreateTaskRequest(
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            UUID projectId,
            UUID assignedToId
    ) {
        this.title = title;
        this.description = description;
        this.taskStatus = taskStatus;
        this.taskPriority = taskPriority;
        this.dueDate = dueDate;
        this.projectId = projectId;
        this.assignedToId = assignedToId;
    }

    public CreateTaskRequest(
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            UUID projectId,
            UUID assignedToId,
            UUID createdById
    ) {
        this(title, description, taskStatus, taskPriority, dueDate, projectId, assignedToId);
    }

    public CreateTaskRequest(
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            UUID projectId,
            UUID assignedToId,
            List<UUID> assigneeIds
    ) {
        this(title, description, taskStatus, taskPriority, dueDate, projectId, assignedToId);
        this.assigneeIds = assigneeIds;
    }
}
