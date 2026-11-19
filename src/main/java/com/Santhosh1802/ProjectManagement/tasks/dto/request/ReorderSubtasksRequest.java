package com.Santhosh1802.ProjectManagement.tasks.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReorderSubtasksRequest {

    @NotEmpty(message = "subtaskIds list cannot be empty")
    private List<UUID> subtaskIds;
}
