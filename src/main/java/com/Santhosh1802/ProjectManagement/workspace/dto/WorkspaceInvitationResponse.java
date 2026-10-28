package com.Santhosh1802.ProjectManagement.workspace.dto;

import com.Santhosh1802.ProjectManagement.workspace.entity.InvitationStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkspaceInvitationResponse {

    private UUID id;
    private UUID workspaceId;
    private String workspaceName;
    private String invitedEmail;
    private WorkspaceRole role;
    private InvitationStatus status;
    private Instant expiresAt;
    private Instant createdAt;
    private String invitationLink;
}
