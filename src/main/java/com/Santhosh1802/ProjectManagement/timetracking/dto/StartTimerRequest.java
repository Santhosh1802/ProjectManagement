package com.Santhosh1802.ProjectManagement.timetracking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StartTimerRequest {

    @NotNull(message = "taskId is required")
    private UUID taskId;

    @Size(max = 500, message = "description must not exceed 500 characters")
    private String description;

    private Boolean billable = Boolean.TRUE;
}
