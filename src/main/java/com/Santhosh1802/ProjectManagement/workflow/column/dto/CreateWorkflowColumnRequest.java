package com.Santhosh1802.ProjectManagement.workflow.column.dto;

import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateWorkflowColumnRequest {

    @NotBlank(message = "Column name is required")
    @Size(min = 1, max = 80, message = "Column name must be between 1 and 80 characters")
    private String name;

    @Size(max = 300, message = "Column description cannot exceed 300 characters")
    private String description;

    @NotNull(message = "Status category is required")
    private TaskStatus statusCategory;

    @Size(max = 32, message = "Color cannot exceed 32 characters")
    private String color;

    @Min(value = 1, message = "WIP limit must be at least 1")
    @Max(value = 500, message = "WIP limit cannot exceed 500")
    private Integer wipLimit;

    private Boolean enforceWipLimit;
}
