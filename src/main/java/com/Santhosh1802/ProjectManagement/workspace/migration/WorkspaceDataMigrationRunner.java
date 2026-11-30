package com.Santhosh1802.ProjectManagement.workspace.migration;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.service.WorkspaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Idempotent startup migration runner that ensures all existing users have
 * a personal workspace provisioned, and all legacy projects without a workspace
 * are associated with their owner's personal workspace.
 */
@Component
@Order(1)
public class WorkspaceDataMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(WorkspaceDataMigrationRunner.class);

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceService workspaceService;

    public WorkspaceDataMigrationRunner(
            UserRepository userRepository,
            ProjectRepository projectRepository,
            WorkspaceService workspaceService
    ) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.workspaceService = workspaceService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        log.info("[MultiTenancy Migration] Starting idempotent workspace migration check...");

        List<User> users = userRepository.findAll();
        int provisionedWorkspaces = 0;
        for (User user : users) {
            Workspace personal = workspaceService.provisionPersonalWorkspace(user);
            if (personal != null) {
                provisionedWorkspaces++;
            }
        }

        List<Project> unassociatedProjects = projectRepository.findByWorkspaceIsNull();
        int migratedProjects = 0;
        for (Project project : unassociatedProjects) {
            if (project.getOwner() != null) {
                Workspace ownerWorkspace = workspaceService.provisionPersonalWorkspace(project.getOwner());
                project.setWorkspace(ownerWorkspace);
                projectRepository.save(project);
                migratedProjects++;
            }
        }

        log.info("[MultiTenancy Migration] Completed: verified {} users, associated {} legacy projects to personal workspaces.",
                provisionedWorkspaces, migratedProjects);
    }
}
