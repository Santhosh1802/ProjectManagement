package com.Santhosh1802.ProjectManagement.workflow.column.dto;

import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateWorkflowColumnRequest {

    @Size(min = 1, max = 80, message = "Column name must be between 1 and 80 characters")
    private String name;

    @Size(max = 300, message = "Column description cannot exceed 300 characters")
    private String description;

    private Boolean clearDescription;

    private TaskStatus statusCategory;

    @Size(max = 32, message = "Color cannot exceed 32 characters")
    private String color;

    @Min(value = 1, message = "WIP limit must be at least 1")
    @Max(value = 500, message = "WIP limit cannot exceed 500")
    private Integer wipLimit;

    private Boolean clearWipLimit;

    private Boolean enforceWipLimit;

    private Boolean archived;

    private UUID fallbackColumnId;

    private Integer sortOrder;
}
