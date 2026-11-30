package com.Santhosh1802.ProjectManagement.search.service;

import com.Santhosh1802.ProjectManagement.comment.entity.Comment;
import com.Santhosh1802.ProjectManagement.comment.repository.CommentRepository;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.search.dto.GlobalSearchResponse;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class GlobalSearchService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;

    @Autowired
    public GlobalSearchService(
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            CommentRepository commentRepository,
            UserRepository userRepository,
            ProjectMemberRepository projectMemberRepository
    ) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    private User getAuthenticatedUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
    }

    private Set<UUID> resolveAccessibleProjectIds(User user, boolean isAdmin, UUID workspaceId) {
        Set<UUID> projectIds = new HashSet<>();
        if (isAdmin) {
            List<Project> all = workspaceId != null
                    ? projectRepository.findByWorkspaceId(workspaceId)
                    : projectRepository.findAll();
            for (Project p : all) {
                projectIds.add(p.getId());
            }
            return projectIds;
        }

        List<Project> owned = projectRepository.findProjectsByOwner(user);
        for (Project p : owned) {
            if (workspaceId == null || (p.getWorkspace() != null && workspaceId.equals(p.getWorkspace().getId()))) {
                projectIds.add(p.getId());
            }
        }
        List<ProjectMember> memberships = projectMemberRepository.findByUserId(
                user.getId(), org.springframework.data.domain.Pageable.unpaged()
        ).getContent();
        for (ProjectMember m : memberships) {
            Project p = m.getProject();
            if (p != null && (workspaceId == null || (p.getWorkspace() != null && workspaceId.equals(p.getWorkspace().getId())))) {
                projectIds.add(p.getId());
            }
        }
        return projectIds;
    }

    @Transactional(readOnly = true)
    public GlobalSearchResponse globalSearch(String rawKeyword, int limit, Authentication authentication) {
        return globalSearch(rawKeyword, limit, authentication, null);
    }

    @Transactional(readOnly = true)
    public GlobalSearchResponse globalSearch(String rawKeyword, int limit, Authentication authentication, UUID workspaceId) {
        if (rawKeyword == null || rawKeyword.trim().length() < 2) {
            return GlobalSearchResponse.builder()
                    .projects(Collections.emptyList())
                    .tasks(Collections.emptyList())
                    .members(Collections.emptyList())
                    .comments(Collections.emptyList())
                    .build();
        }

        String keyword = rawKeyword.trim();
        int safeLimit = Math.max(1, Math.min(limit, 20));

        User currentUser = getAuthenticatedUser(authentication);
        boolean isAdmin = SecurityUtil.isAdmin(authentication);
        boolean isManager = SecurityUtil.isManagerOrAbove(authentication);

        Set<UUID> accessibleProjectIds = resolveAccessibleProjectIds(currentUser, isAdmin, workspaceId);

        // 1. Projects
        List<GlobalSearchResponse.GlobalSearchProjectItem> projectItems = new ArrayList<>();
        if (isAdmin) {
            Page<Project> page = projectRepository.searchAllProjects(
                    keyword, null, null, PageRequest.of(0, safeLimit * 3)
            );
            projectItems = page.getContent().stream()
                    .filter(p -> workspaceId == null || (p.getWorkspace() != null && workspaceId.equals(p.getWorkspace().getId())))
                    .limit(safeLimit)
                    .map(p -> GlobalSearchResponse.GlobalSearchProjectItem.builder()
                            .id(p.getId())
                            .name(p.getName())
                            .description(p.getDescription())
                            .status(p.getProjectStatus() != null ? p.getProjectStatus().name() : null)
                            .ownerName(p.getOwner() != null ? (p.getOwner().getFirstName() + " " + p.getOwner().getLastName()).trim() : null)
                            .dueDate(p.getDueDate())
                            .build()
                    ).toList();
        } else if (!accessibleProjectIds.isEmpty()) {
            Page<Project> ownedPage = projectRepository.searchOwnedProjects(
                    currentUser.getId(), keyword, null, PageRequest.of(0, safeLimit * 2)
            );
            Page<Project> sharedPage = projectRepository.searchSharedProjects(
                    currentUser.getId(), keyword, null, PageRequest.of(0, safeLimit * 2)
            );

            Map<UUID, Project> combined = new LinkedHashMap<>();
            ownedPage.getContent().stream()
                    .filter(p -> workspaceId == null || (p.getWorkspace() != null && workspaceId.equals(p.getWorkspace().getId())))
                    .forEach(p -> combined.put(p.getId(), p));
            sharedPage.getContent().stream()
                    .filter(p -> workspaceId == null || (p.getWorkspace() != null && workspaceId.equals(p.getWorkspace().getId())))
                    .forEach(p -> combined.putIfAbsent(p.getId(), p));

            projectItems = combined.values().stream().limit(safeLimit).map(p -> GlobalSearchResponse.GlobalSearchProjectItem.builder()
                    .id(p.getId())
                    .name(p.getName())
                    .description(p.getDescription())
                    .status(p.getProjectStatus() != null ? p.getProjectStatus().name() : null)
                    .ownerName(p.getOwner() != null ? (p.getOwner().getFirstName() + " " + p.getOwner().getLastName()).trim() : null)
                    .dueDate(p.getDueDate())
                    .build()
            ).toList();
        }

        // 2. Tasks
        List<GlobalSearchResponse.GlobalSearchTaskItem> taskItems = Collections.emptyList();
        if (!accessibleProjectIds.isEmpty()) {
            Page<Task> taskPage = taskRepository.searchTasksInProjects(
                    accessibleProjectIds, keyword, PageRequest.of(0, safeLimit)
            );
            taskItems = taskPage.getContent().stream().map(t -> GlobalSearchResponse.GlobalSearchTaskItem.builder()
                    .id(t.getId())
                    .title(t.getTitle())
                    .description(t.getDescription())
                    .status(t.getTaskStatus() != null ? t.getTaskStatus().name() : null)
                    .priority(t.getTaskPriority() != null ? t.getTaskPriority().name() : null)
                    .projectId(t.getProject() != null ? t.getProject().getId() : null)
                    .projectName(t.getProject() != null ? t.getProject().getName() : null)
                    .assignedToName(t.getAssignedTo() != null ? (t.getAssignedTo().getFirstName() + " " + t.getAssignedTo().getLastName()).trim() : null)
                    .dueDate(t.getDueDate())
                    .build()
            ).toList();
        }

        // 3. Team Members
        List<GlobalSearchResponse.GlobalSearchMemberItem> memberItems = new ArrayList<>();
        if (isAdmin || isManager) {
            Page<User> usersPage = userRepository.searchUsers(
                    keyword, null, true, null, PageRequest.of(0, safeLimit)
            );
            memberItems = usersPage.getContent().stream().map(u -> GlobalSearchResponse.GlobalSearchMemberItem.builder()
                    .id(u.getId())
                    .firstName(u.getFirstName())
                    .lastName(u.getLastName())
                    .email(u.getEmail())
                    .role(u.getUserRole() != null ? u.getUserRole().name() : null)
                    .build()
            ).toList();
        } else if (!accessibleProjectIds.isEmpty()) {
            // Find distinct members in accessible projects
            Set<UUID> memberUserIds = new HashSet<>();
            Map<UUID, User> userMap = new LinkedHashMap<>();
            for (UUID pId : accessibleProjectIds) {
                List<ProjectMember> pMembers = projectMemberRepository.findByProjectId(pId);
                for (ProjectMember pm : pMembers) {
                    if (pm.getUser() != null && memberUserIds.add(pm.getUser().getId())) {
                        String fullName = (pm.getUser().getFirstName() + " " + pm.getUser().getLastName()).toLowerCase();
                        String email = pm.getUser().getEmail().toLowerCase();
                        String lowerKw = keyword.toLowerCase();
                        if (fullName.contains(lowerKw) || email.contains(lowerKw)) {
                            userMap.put(pm.getUser().getId(), pm.getUser());
                        }
                    }
                }
            }
            memberItems = userMap.values().stream().limit(safeLimit).map(u -> GlobalSearchResponse.GlobalSearchMemberItem.builder()
                    .id(u.getId())
                    .firstName(u.getFirstName())
                    .lastName(u.getLastName())
                    .email(u.getEmail())
                    .role(u.getUserRole() != null ? u.getUserRole().name() : null)
                    .build()
            ).toList();
        }

        // 4. Comments
        List<GlobalSearchResponse.GlobalSearchCommentItem> commentItems = Collections.emptyList();
        if (!accessibleProjectIds.isEmpty()) {
            Page<Comment> commentPage = commentRepository.searchComments(
                    accessibleProjectIds, keyword, PageRequest.of(0, safeLimit)
            );
            commentItems = commentPage.getContent().stream().map(c -> {
                String contentSnippet = c.getContent();
                if (contentSnippet != null && contentSnippet.length() > 100) {
                    contentSnippet = contentSnippet.substring(0, 97) + "...";
                }
                String authorName = c.getAuthor() != null
                        ? (c.getAuthor().getFirstName() + " " + c.getAuthor().getLastName()).trim()
                        : "Unknown";
                String taskTitle = c.getTask() != null ? c.getTask().getTitle() : null;
                UUID taskId = c.getTask() != null ? c.getTask().getId() : null;
                UUID projectId = c.getTask() != null && c.getTask().getProject() != null ? c.getTask().getProject().getId() : null;

                return GlobalSearchResponse.GlobalSearchCommentItem.builder()
                        .id(c.getId())
                        .contentSnippet(contentSnippet)
                        .authorName(authorName)
                        .taskId(taskId)
                        .taskTitle(taskTitle)
                        .projectId(projectId)
                        .createdAt(c.getCreatedAt())
                        .build();
            }).toList();
        }

        return GlobalSearchResponse.builder()
                .projects(projectItems)
                .tasks(taskItems)
                .members(memberItems)
                .comments(commentItems)
                .build();
    }
}
