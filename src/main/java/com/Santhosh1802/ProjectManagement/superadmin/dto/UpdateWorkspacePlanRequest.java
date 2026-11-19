package com.Santhosh1802.ProjectManagement.superadmin.dto;

import com.Santhosh1802.ProjectManagement.workspace.entity.PlanTier;
import jakarta.validation.constraints.NotNull;

public record UpdateWorkspacePlanRequest(
        @NotNull(message = "Plan tier is required")
        PlanTier planTier
) {
}
