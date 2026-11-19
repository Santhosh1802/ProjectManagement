package com.Santhosh1802.ProjectManagement.workspace.dto;

import com.Santhosh1802.ProjectManagement.workspace.entity.PlanTier;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkspaceResponse {

    private UUID id;
    private String name;
    private WorkspaceType workspaceType;
    private UUID ownerId;
    private String ownerName;
    private WorkspaceStatus status;
    private PlanTier planTier;
    private int maxProjects;
    private int maxMembers;
    private int maxWorkflowRules;
    private WorkspaceRole currentUserRole;
    private long memberCount;
    private long projectCount;
    private Instant createdAt;
}
