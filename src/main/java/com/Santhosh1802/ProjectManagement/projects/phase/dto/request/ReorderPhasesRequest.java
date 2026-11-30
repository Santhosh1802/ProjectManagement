package com.Santhosh1802.ProjectManagement.projects.phase.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReorderPhasesRequest {

    @NotEmpty(message = "phaseIds list cannot be empty")
    private List<UUID> phaseIds;
}
