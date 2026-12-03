package com.Santhosh1802.ProjectManagement.timetracking.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StopTimerRequest {

    @Size(max = 500, message = "description must not exceed 500 characters")
    private String description;

    private Boolean billable;
}
