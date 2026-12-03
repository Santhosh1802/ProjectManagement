package com.Santhosh1802.ProjectManagement.integrations.authorization;

import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMemberStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component("integrationAuthorization")
public class IntegrationAuthorization {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;

    public IntegrationAuthorization(
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository
    ) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
    }

    public boolean canManageWorkspaceIntegrations(UUID workspaceId, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        String email = authentication.getName();
        Optional<Workspace> wsOpt = workspaceRepository.findById(workspaceId);
        if (wsOpt.isEmpty()) {
            return false;
        }
        Workspace ws = wsOpt.get();
        if (ws.getOwner() != null && email.equalsIgnoreCase(ws.getOwner().getEmail())) {
            return true;
        }
        Optional<WorkspaceMember> memberOpt = workspaceMemberRepository
                .findByWorkspaceIdAndUserEmail(workspaceId, email);
        return memberOpt.isPresent()
                && memberOpt.get().getStatus() == WorkspaceMemberStatus.ACTIVE
                && (memberOpt.get().getRole() == WorkspaceRole.OWNER
                || memberOpt.get().getRole() == WorkspaceRole.ADMIN);
    }

    public boolean canViewWorkspaceIntegrations(UUID workspaceId, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (canManageWorkspaceIntegrations(workspaceId, authentication)) {
            return true;
        }
        String email = authentication.getName();
        Optional<WorkspaceMember> memberOpt = workspaceMemberRepository
                .findByWorkspaceIdAndUserEmail(workspaceId, email);
        return memberOpt.isPresent()
                && memberOpt.get().getStatus() == WorkspaceMemberStatus.ACTIVE;
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName());
    }
}
