package com.Santhosh1802.ProjectManagement.superadmin.dto;

import com.Santhosh1802.ProjectManagement.workspace.entity.PlanTier;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType;

import java.time.Instant;
import java.util.UUID;

public record SuperAdminWorkspaceResponse(
        UUID id,
        String name,
        WorkspaceType workspaceType,
        WorkspaceStatus status,
        PlanTier planTier,
        int maxProjects,
        int maxMembers,
        int maxWorkflowRules,
        UUID ownerId,
        String ownerName,
        String ownerEmail,
        long memberCount,
        long projectCount,
        Instant createdAt
) {
}
