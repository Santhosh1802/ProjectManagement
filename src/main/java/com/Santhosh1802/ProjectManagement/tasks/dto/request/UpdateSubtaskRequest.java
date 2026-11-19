package com.Santhosh1802.ProjectManagement.tasks.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSubtaskRequest {

    @Size(min = 1, max = 200, message = "Subtask title must be between 1 and 200 characters")
    private String title;

    private Boolean completed;

    private UUID assignedToId;

    private Boolean clearAssignee;

    private Instant dueDate;

    private Boolean clearDueDate;

    private Integer sortOrder;
}
