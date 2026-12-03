package com.Santhosh1802.ProjectManagement.gitops.authorization;

import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.projects.authorization.ProjectMemberAuthorization;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectRole;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component("gitOpsAuthorization")
public class GitOpsAuthorization {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectMemberAuthorization projectMemberAuthorization;
    private final TaskRepository taskRepository;

    public GitOpsAuthorization(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            ProjectMemberAuthorization projectMemberAuthorization,
            TaskRepository taskRepository
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectMemberAuthorization = projectMemberAuthorization;
        this.taskRepository = taskRepository;
    }

    public boolean canViewProjectGit(UUID projectId, Authentication authentication) {
        if (!isAuthenticated(authentication) || projectId == null) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        return projectMemberAuthorization.isMemberOfProject(projectId, authentication);
    }

    public boolean canManageProjectGit(UUID projectId, Authentication authentication) {
        if (!isAuthenticated(authentication) || projectId == null) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        String email = authentication.getName();
        Optional<Project> projectOpt = projectRepository.findById(projectId);
        if (projectOpt.isEmpty()) {
            return false;
        }
        Project project = projectOpt.get();
        if (project.getCreatedBy() != null && email.equalsIgnoreCase(project.getCreatedBy().getEmail())) {
            return true;
        }
        Optional<ProjectMember> memberOpt = projectMemberRepository
                .findByProjectIdAndUserEmail(projectId, email);
        return memberOpt.isPresent()
                && (memberOpt.get().getRole() == ProjectRole.OWNER
                || memberOpt.get().getRole() == ProjectRole.MANAGER);
    }

    public boolean canAccessTaskGit(UUID taskId, Authentication authentication) {
        if (!isAuthenticated(authentication) || taskId == null) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        Optional<Task> taskOpt = taskRepository.findById(taskId);
        if (taskOpt.isEmpty() || taskOpt.get().getProject() == null) {
            return false;
        }
        return canViewProjectGit(taskOpt.get().getProject().getId(), authentication);
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName());
    }
}
