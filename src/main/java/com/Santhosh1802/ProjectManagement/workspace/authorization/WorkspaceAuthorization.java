package com.Santhosh1802.ProjectManagement.workspace.authorization;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMemberStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component("workspaceAuthorization")
public class WorkspaceAuthorization {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;

    public WorkspaceAuthorization(
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            UserRepository userRepository
    ) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.userRepository = userRepository;
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getName());
    }

    public boolean isMember(UUID workspaceId, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil.isAdmin(authentication)) {
            return true;
        }

        return workspaceRepository.findById(workspaceId)
                .map(workspace -> {
                    if (workspace.getOwner().getEmail().equals(authentication.getName())) {
                        return true;
                    }
                    return workspaceMemberRepository.findByWorkspaceIdAndUserEmail(workspaceId, authentication.getName())
                            .filter(m -> m.getStatus() == WorkspaceMemberStatus.ACTIVE)
                            .isPresent();
                })
                .orElse(false);
    }

    public boolean isAdminOrOwner(UUID workspaceId, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil.isAdmin(authentication)) {
            return true;
        }

        return workspaceRepository.findById(workspaceId)
                .map(workspace -> {
                    if (workspace.getOwner().getEmail().equals(authentication.getName())) {
                        return true;
                    }
                    Optional<WorkspaceMember> member = workspaceMemberRepository.findByWorkspaceIdAndUserEmail(workspaceId, authentication.getName());
                    return member.isPresent() &&
                            member.get().getStatus() == WorkspaceMemberStatus.ACTIVE &&
                            (member.get().getRole() == WorkspaceRole.OWNER || member.get().getRole() == WorkspaceRole.ADMIN);
                })
                .orElse(false);
    }

    public boolean isOwner(UUID workspaceId, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil.isAdmin(authentication)) {
            return true;
        }

        return workspaceRepository.findById(workspaceId)
                .map(workspace -> workspace.getOwner().getEmail().equals(authentication.getName()))
                .orElse(false);
    }
}
