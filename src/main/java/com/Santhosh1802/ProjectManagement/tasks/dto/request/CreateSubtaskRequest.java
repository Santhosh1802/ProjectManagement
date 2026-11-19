package com.Santhosh1802.ProjectManagement.tasks.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateSubtaskRequest {

    @NotBlank(message = "Subtask title is required")
    @Size(min = 1, max = 200, message = "Subtask title must be between 1 and 200 characters")
    private String title;

    private UUID assignedToId;

    private Instant dueDate;
}
