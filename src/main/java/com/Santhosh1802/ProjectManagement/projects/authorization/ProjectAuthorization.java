package com.Santhosh1802.ProjectManagement.projects.authorization;

import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectRole;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMemberStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component("projectAuthorization")
public class ProjectAuthorization {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final AccessPolicyService accessPolicyService;

    public ProjectAuthorization(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository
    ) {
        this(projectRepository, projectMemberRepository, null, null);
    }

    @Autowired
    public ProjectAuthorization(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            @Autowired(required = false) WorkspaceMemberRepository workspaceMemberRepository,
            @Autowired(required = false) AccessPolicyService accessPolicyService
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.accessPolicyService = accessPolicyService;
    }

    public boolean isOwner(
            UUID projectId,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return false;
        }

        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }

        String email = authentication.getName();

        return projectRepository.findById(projectId)
                .map(project -> {
                    if (project.getOwner() != null && project.getOwner().getEmail().equalsIgnoreCase(email)) {
                        return true;
                    }
                    boolean allowProjectManagerEdit = accessPolicyService == null
                            || accessPolicyService.getPolicy().projectManagerCanEditProject();
                    if (allowProjectManagerEdit
                            && projectMemberRepository.existsByProjectIdAndUserEmailAndProjectRole(
                            projectId, email, ProjectRole.MANAGER)) {
                        return true;
                    }
                    return isWorkspaceAdminOrOwner(project.getWorkspace(), email);
                })
                .orElse(false);
    }

    public boolean canView(
            UUID projectId,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return false;
        }

        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }

        String email = authentication.getName();

        return projectRepository.findById(projectId)
                .map(project -> {
                    if (project.getOwner() != null && project.getOwner().getEmail().equalsIgnoreCase(email)) {
                        return true;
                    }
                    if (projectMemberRepository.existsByProjectIdAndUserEmail(projectId, email)) {
                        return true;
                    }
                    if (project.getWorkspace() != null) {
                        if (project.getWorkspace().getOwner() != null
                                && project.getWorkspace().getOwner().getEmail().equalsIgnoreCase(email)) {
                            return true;
                        }
                        if (workspaceMemberRepository != null) {
                            Optional<WorkspaceMember> wm = workspaceMemberRepository
                                    .findByWorkspaceIdAndUserEmail(project.getWorkspace().getId(), email);
                            if (wm.isPresent() && wm.get().getStatus() == WorkspaceMemberStatus.ACTIVE) {
                                return true;
                            }
                        }
                    }
                    return false;
                })
                .orElse(false);
    }

    private boolean isWorkspaceAdminOrOwner(Workspace workspace, String email) {
        if (workspace == null) {
            return false;
        }
        boolean orgAdminAllowed = accessPolicyService == null
                || accessPolicyService.getPolicy().orgAdminCanManageAllProjects();
        if (!orgAdminAllowed) {
            return false;
        }
        if (workspace.getOwner() != null && workspace.getOwner().getEmail().equalsIgnoreCase(email)) {
            return true;
        }
        if (workspaceMemberRepository != null) {
            Optional<WorkspaceMember> wm = workspaceMemberRepository
                    .findByWorkspaceIdAndUserEmail(workspace.getId(), email);
            return wm.isPresent()
                    && wm.get().getStatus() == WorkspaceMemberStatus.ACTIVE
                    && (wm.get().getRole() == WorkspaceRole.OWNER || wm.get().getRole() == WorkspaceRole.ADMIN);
        }
        return false;
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated();
    }
}
