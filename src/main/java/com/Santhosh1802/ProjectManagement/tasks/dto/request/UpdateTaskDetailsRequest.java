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
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateTaskDetailsRequest {

    @NotNull(message = "id is required")
    private UUID id;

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

    @NotNull(message = "dueDate is required")
    private Instant dueDate;

    @NotNull(message = "project id is required")
    private UUID projectId;

    @NotNull(message = "assigned to id is required")
    private UUID assignedToId;

    @NotNull(message = "created by id is required")
    private UUID createdById;

    private List<UUID> assigneeIds;

    private Instant startDate;

    private Boolean clearStartDate;

    private Boolean milestone;

    private UUID phaseId;

    private Boolean clearPhase;

    private UUID workflowColumnId;

    @DecimalMin(value = "0.00", message = "estimatedHours cannot be negative")
    @DecimalMax(value = "10000.00", message = "estimatedHours cannot exceed 10000 hours")
    private BigDecimal estimatedHours;

    private Boolean clearEstimatedHours;

    public UpdateTaskDetailsRequest(
            UUID id,
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            UUID projectId,
            UUID assignedToId,
            UUID createdById,
            List<UUID> assigneeIds,
            Instant startDate,
            Boolean clearStartDate,
            Boolean milestone,
            UUID phaseId,
            Boolean clearPhase,
            UUID workflowColumnId
    ) {
        this(
                id,
                title,
                description,
                taskStatus,
                taskPriority,
                dueDate,
                projectId,
                assignedToId,
                createdById,
                assigneeIds,
                startDate,
                clearStartDate,
                milestone,
                phaseId,
                clearPhase,
                workflowColumnId,
                null,
                null
        );
    }

    public UpdateTaskDetailsRequest(
            UUID id,
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            UUID projectId,
            UUID assignedToId,
            UUID createdById,
            List<UUID> assigneeIds,
            Instant startDate,
            Boolean clearStartDate,
            Boolean milestone,
            UUID phaseId,
            Boolean clearPhase
    ) {
        this(
                id,
                title,
                description,
                taskStatus,
                taskPriority,
                dueDate,
                projectId,
                assignedToId,
                createdById,
                assigneeIds,
                startDate,
                clearStartDate,
                milestone,
                phaseId,
                clearPhase,
                null
        );
    }

    public UpdateTaskDetailsRequest(
            UUID id,
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            UUID projectId,
            UUID assignedToId,
            UUID createdById
    ) {
        this(id, title, description, taskStatus, taskPriority, dueDate, projectId, assignedToId, createdById, null);
    }

    public UpdateTaskDetailsRequest(
            UUID id,
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            UUID projectId,
            UUID assignedToId,
            UUID createdById,
            List<UUID> assigneeIds
    ) {
        this(
                id,
                title,
                description,
                taskStatus,
                taskPriority,
                dueDate,
                projectId,
                assignedToId,
                createdById,
                assigneeIds,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}
