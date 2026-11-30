package com.Santhosh1802.ProjectManagement.workflow.column.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReorderWorkflowColumnsRequest {

    @NotEmpty(message = "columnIds list cannot be empty")
    private List<UUID> columnIds;
}
