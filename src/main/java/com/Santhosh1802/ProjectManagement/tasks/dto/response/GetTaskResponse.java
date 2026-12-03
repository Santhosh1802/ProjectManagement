package com.Santhosh1802.ProjectManagement.tasks.dto.response;

import com.Santhosh1802.ProjectManagement.projects.dto.response.GetProjectResponse;
import com.Santhosh1802.ProjectManagement.users.dto.response.GetUserResponse;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskPriority;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GetTaskResponse {
    private UUID id;
    private String title;
    private String description;
    private TaskStatus taskStatus;
    private TaskPriority taskPriority;
    private Instant dueDate;
    private GetProjectResponse project;
    private GetUserResponse assignedTo;
    private GetUserResponse createdBy;
    private Instant createdAt;
    private Instant updatedAt;
    private List<GetUserResponse> assignees = new ArrayList<>();
    private long subtaskCount;
    private long completedSubtaskCount;
    private Instant startDate;
    private boolean milestone;
    private UUID phaseId;
    private String phaseName;
    private String phaseColor;
    private UUID workflowColumnId;
    private String workflowColumnName;
    private String workflowColumnColor;
    private BigDecimal estimatedHours;
    private long loggedMinutes;

    public GetTaskResponse(
            UUID id,
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            GetProjectResponse project,
            GetUserResponse assignedTo,
            GetUserResponse createdBy,
            Instant createdAt,
            Instant updatedAt,
            List<GetUserResponse> assignees,
            long subtaskCount,
            long completedSubtaskCount,
            Instant startDate,
            boolean milestone,
            UUID phaseId,
            String phaseName,
            String phaseColor,
            UUID workflowColumnId,
            String workflowColumnName,
            String workflowColumnColor
    ) {
        this(
                id,
                title,
                description,
                taskStatus,
                taskPriority,
                dueDate,
                project,
                assignedTo,
                createdBy,
                createdAt,
                updatedAt,
                assignees,
                subtaskCount,
                completedSubtaskCount,
                startDate,
                milestone,
                phaseId,
                phaseName,
                phaseColor,
                workflowColumnId,
                workflowColumnName,
                workflowColumnColor,
                null,
                0L
        );
    }

    public GetTaskResponse(
            UUID id,
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            GetProjectResponse project,
            GetUserResponse assignedTo,
            GetUserResponse createdBy,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(
                id,
                title,
                description,
                taskStatus,
                taskPriority,
                dueDate,
                project,
                assignedTo,
                createdBy,
                createdAt,
                updatedAt,
                assignedTo != null ? List.of(assignedTo) : List.of(),
                0L,
                0L
        );
    }

    public GetTaskResponse(
            UUID id,
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            GetProjectResponse project,
            GetUserResponse assignedTo,
            GetUserResponse createdBy,
            Instant createdAt,
            Instant updatedAt,
            List<GetUserResponse> assignees,
            long subtaskCount,
            long completedSubtaskCount
    ) {
        this(
                id,
                title,
                description,
                taskStatus,
                taskPriority,
                dueDate,
                project,
                assignedTo,
                createdBy,
                createdAt,
                updatedAt,
                assignees,
                subtaskCount,
                completedSubtaskCount,
                null,
                false,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    public GetTaskResponse(
            UUID id,
            String title,
            String description,
            TaskStatus taskStatus,
            TaskPriority taskPriority,
            Instant dueDate,
            GetProjectResponse project,
            GetUserResponse assignedTo,
            GetUserResponse createdBy,
            Instant createdAt,
            Instant updatedAt,
            List<GetUserResponse> assignees,
            long subtaskCount,
            long completedSubtaskCount,
            Instant startDate,
            boolean milestone,
            UUID phaseId,
            String phaseName,
            String phaseColor
    ) {
        this(
                id,
                title,
                description,
                taskStatus,
                taskPriority,
                dueDate,
                project,
                assignedTo,
                createdBy,
                createdAt,
                updatedAt,
                assignees,
                subtaskCount,
                completedSubtaskCount,
                startDate,
                milestone,
                phaseId,
                phaseName,
                phaseColor,
                null,
                null,
                null
        );
    }
}
