package com.Santhosh1802.ProjectManagement.workspace.dto;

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
    private WorkspaceRole currentUserRole;
    private long memberCount;
    private long projectCount;
    private Instant createdAt;
}
