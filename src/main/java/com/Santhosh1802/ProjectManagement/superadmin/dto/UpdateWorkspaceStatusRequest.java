package com.Santhosh1802.ProjectManagement.superadmin.dto;

import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateWorkspaceStatusRequest(
        @NotNull(message = "Workspace status is required")
        WorkspaceStatus status
) {
}
