package com.Santhosh1802.ProjectManagement.timetracking.authorization;

import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.projects.authorization.ProjectAuthorization;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectRole;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.timetracking.entity.TimeEntry;
import com.Santhosh1802.ProjectManagement.timetracking.repository.TimeEntryRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component("timeTrackingAuthorization")
public class TimeTrackingAuthorization {

    private final TaskRepository taskRepository;
    private final TimeEntryRepository timeEntryRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectAuthorization projectAuthorization;
    private final UserRepository userRepository;

    public TimeTrackingAuthorization(
            TaskRepository taskRepository,
            TimeEntryRepository timeEntryRepository,
            ProjectMemberRepository projectMemberRepository,
            ProjectAuthorization projectAuthorization,
            UserRepository userRepository
    ) {
        this.taskRepository = taskRepository;
        this.timeEntryRepository = timeEntryRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectAuthorization = projectAuthorization;
        this.userRepository = userRepository;
    }

    /**
     * Users can log time on a task if they are:
     * - Platform ADMIN
     * - Project Owner or Project MANAGER (or Workspace ADMIN/OWNER via projectAuthorization.isOwner)
     * - An active Project MEMBER (not VIEWER) or assigned directly to the task
     */
    public boolean canLogTimeOnTask(UUID taskId, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        String email = authentication.getName();
        Optional<Task> taskOpt = taskRepository.findById(taskId);
        if (taskOpt.isEmpty()) {
            return false;
        }
        Task task = taskOpt.get();
        Project project = task.getProject();
        if (project == null) {
            return false;
        }
        if (projectAuthorization.isOwner(project.getId(), authentication)) {
            return true;
        }
        if (taskRepository.isUserAssignedToTask(taskId, email)) {
            return true;
        }
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return false;
        }
        Optional<ProjectMember> memberOpt = projectMemberRepository.findByProjectIdAndUserId(
                project.getId(),
                userOpt.get().getId()
        );
        return memberOpt.isPresent() && memberOpt.get().getProjectRole() != ProjectRole.VIEWER;
    }

    /**
     * Users can edit or delete a time entry if they own the entry OR can manage the project.
     */
    public boolean canModifyTimeEntry(UUID entryId, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        String email = authentication.getName();
        Optional<TimeEntry> entryOpt = timeEntryRepository.findById(entryId);
        if (entryOpt.isEmpty()) {
            return false;
        }
        TimeEntry entry = entryOpt.get();
        if (entry.getUser() != null && email.equalsIgnoreCase(entry.getUser().getEmail())) {
            return true;
        }
        return entry.getProject() != null
                && projectAuthorization.isOwner(entry.getProject().getId(), authentication);
    }

    /**
     * Users can view their own timesheet, or if projectId is provided and they manage that project,
     * they can inspect another member's timesheet for that project.
     */
    public boolean canViewTimesheet(UUID targetUserId, UUID projectId, Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        String email = authentication.getName();
        if (targetUserId == null) {
            return true;
        }
        Optional<User> currentUser = userRepository.findByEmail(email);
        if (currentUser.isPresent() && currentUser.get().getId().equals(targetUserId)) {
            return true;
        }
        return projectId != null && projectAuthorization.isOwner(projectId, authentication);
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName());
    }
}
