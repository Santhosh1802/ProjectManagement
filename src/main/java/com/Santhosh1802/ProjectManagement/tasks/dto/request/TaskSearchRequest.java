package com.Santhosh1802.ProjectManagement.tasks.dto.request;

import com.Santhosh1802.ProjectManagement.tasks.entity.TaskPriority;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskSearchRequest {

    private String keyword;

    private List<TaskStatus> statuses;

    private List<TaskPriority> priorities;

    private List<UUID> projectIds;

    private UUID workflowColumnId;

    private UUID assignedToId;

    private UUID createdById;

    private Boolean unassigned;

    private Boolean overdue;

    private Instant dueBefore;

    private Instant dueAfter;

    private Instant createdBefore;

    private Instant createdAfter;

    @Builder.Default
    private String sortBy = "createdAt";

    @Builder.Default
    private String sortOrder = "desc";

    @Min(value = 0, message = "Page cannot be less than 0")
    @Builder.Default
    private Integer page = 0;

    @Min(value = 1, message = "Size must be at least 1")
    @Max(value = 100, message = "Size cannot exceed 100")
    @Builder.Default
    private Integer size = 10;
}
