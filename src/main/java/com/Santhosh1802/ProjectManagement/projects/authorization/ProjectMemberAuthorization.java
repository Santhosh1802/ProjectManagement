package com.Santhosh1802.ProjectManagement.projects.authorization;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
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

@Component("projectMemberAuthorization")
public class ProjectMemberAuthorization {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final AccessPolicyService accessPolicyService;

    public ProjectMemberAuthorization(
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository
    ) {
        this(projectMemberRepository, projectRepository, null, null);
    }

    @Autowired
    public ProjectMemberAuthorization(
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            @Autowired(required = false) WorkspaceMemberRepository workspaceMemberRepository,
            @Autowired(required = false) AccessPolicyService accessPolicyService
    ) {
        this.projectMemberRepository = projectMemberRepository;
        this.projectRepository = projectRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.accessPolicyService = accessPolicyService;
    }

    public boolean canViewProject(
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
                    return isWorkspaceMemberOrOwner(project.getWorkspace(), email);
                })
                .orElse(false);
    }

    public boolean canManageProject(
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

        Optional<Project> projectOpt = projectRepository.findById(projectId);
        if (projectOpt.isPresent()) {
            Project project = projectOpt.get();
            if (project.getOwner() != null && project.getOwner().getEmail().equalsIgnoreCase(email)) {
                return true;
            }
            if (isWorkspaceAdminOrOwner(project.getWorkspace(), email)) {
                return true;
            }
        }

        boolean allowManager = accessPolicyService == null
                || accessPolicyService.getPolicy().projectManagerCanManageMembers();
        if (!allowManager) {
            return false;
        }

        return projectMemberRepository
                .existsByProjectIdAndUserEmailAndProjectRole(
                        projectId,
                        email,
                        ProjectRole.MANAGER
                );
    }

    public boolean canViewMember(
            UUID projectMemberId,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return false;
        }

        return projectMemberRepository.findById(projectMemberId)
                .map(ProjectMember::getProject)
                .map(project ->
                        canViewProject(
                                project.getId(),
                                authentication
                        )
                )
                .orElse(false);
    }

    public boolean canManageProjectMember(
            UUID projectMemberId,
            ProjectRole projectRole,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return false;
        }

        return projectMemberRepository.findById(projectMemberId)
                .map(ProjectMember::getProject)
                .map(project ->
                        canManageProject(
                                project.getId(),
                                authentication
                        )
                )
                .orElse(false);
    }

    public boolean canManageMember(
            UUID projectMemberId,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return false;
        }

        return projectMemberRepository.findById(projectMemberId)
                .map(ProjectMember::getProject)
                .map(project ->
                        canManageProject(
                                project.getId(),
                                authentication
                        )
                )
                .orElse(false);
    }

    private boolean isWorkspaceMemberOrOwner(Workspace workspace, String email) {
        if (workspace == null) {
            return false;
        }
        if (workspace.getOwner() != null && workspace.getOwner().getEmail().equalsIgnoreCase(email)) {
            return true;
        }
        if (workspaceMemberRepository != null) {
            Optional<WorkspaceMember> wm = workspaceMemberRepository
                    .findByWorkspaceIdAndUserEmail(workspace.getId(), email);
            return wm.isPresent() && wm.get().getStatus() == WorkspaceMemberStatus.ACTIVE;
        }
        return false;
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
