package com.Santhosh1802.ProjectManagement.timetracking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateTimeEntryRequest {

    @NotNull(message = "taskId is required")
    private UUID taskId;

    @NotNull(message = "durationMinutes is required")
    @Min(value = 1, message = "durationMinutes must be at least 1 minute")
    @Max(value = 1440, message = "durationMinutes cannot exceed 1440 minutes (24 hours)")
    private Integer durationMinutes;

    private Instant startedAt;

    @Size(max = 500, message = "description must not exceed 500 characters")
    private String description;

    private Boolean billable = Boolean.TRUE;
}
