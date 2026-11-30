package com.Santhosh1802.ProjectManagement.superadmin.service;

import com.Santhosh1802.ProjectManagement.audit.dto.response.ActivityLogResponse;
import com.Santhosh1802.ProjectManagement.audit.entity.ActivityLog;
import com.Santhosh1802.ProjectManagement.audit.repository.ActivityLogRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.platform.kafka.KafkaPipelineStatusService;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.superadmin.dto.PlatformOverviewResponse;
import com.Santhosh1802.ProjectManagement.superadmin.dto.SuperAdminUserResponse;
import com.Santhosh1802.ProjectManagement.superadmin.dto.SuperAdminWorkspaceResponse;
import com.Santhosh1802.ProjectManagement.platform.dto.PageResponse;
import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import com.Santhosh1802.ProjectManagement.workflow.repository.WorkflowExecutionLogRepository;
import com.Santhosh1802.ProjectManagement.workspace.entity.PlanTier;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType;
import com.Santhosh1802.ProjectManagement.workspace.exception.WorkspaceNotFoundException;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SuperAdminService {

    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final ActivityLogRepository activityLogRepository;
    private final WorkflowExecutionLogRepository workflowExecutionLogRepository;
    private final KafkaPipelineStatusService kafkaPipelineStatusService;
    private final AccessPolicyService accessPolicyService;

    public SuperAdminService(
            UserRepository userRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            ActivityLogRepository activityLogRepository,
            WorkflowExecutionLogRepository workflowExecutionLogRepository,
            KafkaPipelineStatusService kafkaPipelineStatusService,
            @org.springframework.beans.factory.annotation.Autowired(required = false) AccessPolicyService accessPolicyService
    ) {
        this.userRepository = userRepository;
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.activityLogRepository = activityLogRepository;
        this.workflowExecutionLogRepository = workflowExecutionLogRepository;
        this.kafkaPipelineStatusService = kafkaPipelineStatusService;
        this.accessPolicyService = accessPolicyService;
    }

    @Transactional(readOnly = true)
    public PlatformOverviewResponse getPlatformOverview() {
        List<User> allUsers = userRepository.findAll();
        long totalUsers = allUsers.size();
        long activeUsers = allUsers.stream().filter(u -> Boolean.TRUE.equals(u.getIsActive())).count();
        long verifiedUsers = allUsers.stream().filter(u -> Boolean.TRUE.equals(u.getEmailVerified())).count();

        List<Workspace> allWorkspaces = workspaceRepository.findAll();
        long totalWorkspaces = allWorkspaces.size();
        long orgWorkspaces = allWorkspaces.stream().filter(w -> w.getWorkspaceType() == WorkspaceType.ORGANIZATION).count();
        long personalWorkspaces = allWorkspaces.stream().filter(w -> w.getWorkspaceType() == WorkspaceType.PERSONAL).count();
        long activeWorkspaces = allWorkspaces.stream().filter(w -> w.getStatus() == WorkspaceStatus.ACTIVE).count();
        long suspendedWorkspaces = allWorkspaces.stream().filter(w -> w.getStatus() == WorkspaceStatus.SUSPENDED).count();

        long totalProjects = projectRepository.count();
        long totalTasks = taskRepository.count();
        long totalWorkflowExecutions = workflowExecutionLogRepository.count();

        return new PlatformOverviewResponse(
                totalUsers,
                activeUsers,
                verifiedUsers,
                totalWorkspaces,
                orgWorkspaces,
                personalWorkspaces,
                activeWorkspaces,
                suspendedWorkspaces,
                totalProjects,
                totalTasks,
                totalWorkflowExecutions,
                kafkaPipelineStatusService.getSnapshot()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<SuperAdminWorkspaceResponse> getAllWorkspaces(
            String keyword,
            WorkspaceType type,
            WorkspaceStatus status,
            int page,
            int size
    ) {
        String normalizedKeyword = keyword != null ? keyword.trim().toLowerCase() : "";
        List<SuperAdminWorkspaceResponse> filtered = workspaceRepository
                .findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .filter(w -> type == null || w.getWorkspaceType() == type)
                .filter(w -> status == null || w.getStatus() == status)
                .filter(w -> normalizedKeyword.isEmpty()
                        || (w.getName() != null && w.getName().toLowerCase().contains(normalizedKeyword))
                        || (w.getOwner() != null && w.getOwner().getEmail().toLowerCase().contains(normalizedKeyword)))
                .map(this::toWorkspaceResponse)
                .toList();

        return paginateList(filtered, page, size);
    }

    @Transactional
    public SuperAdminWorkspaceResponse updateWorkspaceStatus(UUID workspaceId, WorkspaceStatus newStatus) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found with id: " + workspaceId));
        workspace.setStatus(newStatus);
        Workspace saved = workspaceRepository.save(workspace);
        return toWorkspaceResponse(saved);
    }

    @Transactional
    public SuperAdminWorkspaceResponse updateWorkspacePlan(UUID workspaceId, PlanTier planTier) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found with id: " + workspaceId));
        workspace.setPlanTier(planTier);
        Workspace saved = workspaceRepository.save(workspace);
        return toWorkspaceResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<SuperAdminUserResponse> getAllUsers(
            String keyword,
            UserRole role,
            Boolean isActive,
            int page,
            int size
    ) {
        String normalizedKeyword = keyword != null ? keyword.trim().toLowerCase() : "";
        List<SuperAdminUserResponse> filtered = userRepository
                .findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .filter(u -> role == null || u.getUserRole() == role)
                .filter(u -> isActive == null || Boolean.valueOf(Boolean.TRUE.equals(u.getIsActive())).equals(isActive))
                .filter(u -> normalizedKeyword.isEmpty()
                        || (u.getEmail() != null && u.getEmail().toLowerCase().contains(normalizedKeyword))
                        || (u.getFirstName() != null && u.getFirstName().toLowerCase().contains(normalizedKeyword))
                        || (u.getLastName() != null && u.getLastName().toLowerCase().contains(normalizedKeyword)))
                .map(this::toUserResponse)
                .toList();

        return paginateList(filtered, page, size);
    }

    @Transactional
    public SuperAdminUserResponse updateUserRole(UUID userId, UserRole newRole, Authentication authentication) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));

        if (authentication != null && target.getEmail().equalsIgnoreCase(authentication.getName()) && newRole != UserRole.SUPER_ADMIN) {
            throw new IllegalArgumentException("You cannot demote your own SUPER_ADMIN account.");
        }

        target.setUserRole(newRole);
        return toUserResponse(userRepository.save(target));
    }

    @Transactional
    public SuperAdminUserResponse updateUserActiveStatus(UUID userId, boolean isActive, Authentication authentication) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));

        if (authentication != null && target.getEmail().equalsIgnoreCase(authentication.getName()) && !isActive) {
            throw new IllegalArgumentException("You cannot deactivate your own SUPER_ADMIN account.");
        }

        target.setIsActive(isActive);
        return toUserResponse(userRepository.save(target));
    }

    @Transactional
    public SuperAdminUserResponse verifyUserEmail(UUID userId) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));
        target.setEmailVerified(true);
        return toUserResponse(userRepository.save(target));
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityLogResponse> getPlatformAuditLogs(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        Page<ActivityLog> logPage = activityLogRepository.findAll(
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        List<ActivityLogResponse> items = logPage.getContent().stream()
                .map(l -> new ActivityLogResponse(
                        l.getId(),
                        l.getTaskId(),
                        l.getProjectId(),
                        l.getActorId(),
                        l.getActorName(),
                        l.getActorEmail(),
                        l.getActionType(),
                        l.getDetails(),
                        l.getCreatedAt()
                ))
                .toList();

        return new PageResponse<>(
                items,
                logPage.getNumber(),
                logPage.getSize(),
                logPage.getTotalElements(),
                logPage.getTotalPages(),
                logPage.isFirst(),
                logPage.isLast()
        );
    }

    private SuperAdminWorkspaceResponse toWorkspaceResponse(Workspace w) {
        String ownerName = w.getOwner() != null
                ? (w.getOwner().getFirstName() + (w.getOwner().getLastName() != null ? " " + w.getOwner().getLastName() : "")).trim()
                : "Unknown";
        String ownerEmail = w.getOwner() != null ? w.getOwner().getEmail() : "";
        UUID ownerId = w.getOwner() != null ? w.getOwner().getId() : null;
        long memberCount = workspaceMemberRepository.findByWorkspaceId(w.getId()).size();
        long projectCount = workspaceRepository.countProjectsByWorkspaceId(w.getId());

        PlanTier plan = w.getPlanTier() != null ? w.getPlanTier() : PlanTier.FREE;
        int maxProjects = accessPolicyService != null ? accessPolicyService.getMaxProjectsForPlan(plan) : plan.getMaxProjects();
        int maxMembers = accessPolicyService != null ? accessPolicyService.getMaxMembersForPlan(plan) : plan.getMaxMembers();
        int maxWorkflowRules = accessPolicyService != null ? accessPolicyService.getMaxWorkflowRulesForPlan(plan) : plan.getMaxWorkflowRules();

        return new SuperAdminWorkspaceResponse(
                w.getId(),
                w.getName(),
                w.getWorkspaceType(),
                w.getStatus(),
                plan,
                maxProjects,
                maxMembers,
                maxWorkflowRules,
                ownerId,
                ownerName,
                ownerEmail,
                memberCount,
                projectCount,
                w.getCreatedAt()
        );
    }

    private SuperAdminUserResponse toUserResponse(User u) {
        return new SuperAdminUserResponse(
                u.getId(),
                u.getFirstName(),
                u.getLastName(),
                u.getEmail(),
                u.getUserRole(),
                u.getIsActive(),
                u.getEmailVerified(),
                u.getCreatedAt(),
                u.getLastLoginAt()
        );
    }

    private <T> PageResponse<T> paginateList(List<T> all, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int total = all.size();
        int fromIndex = Math.min(safePage * safeSize, total);
        int toIndex = Math.min(fromIndex + safeSize, total);
        List<T> slice = all.subList(fromIndex, toIndex);
        int totalPages = (int) Math.ceil((double) total / safeSize);

        return new PageResponse<>(
                slice,
                safePage,
                safeSize,
                total,
                totalPages,
                safePage == 0,
                safePage >= Math.max(0, totalPages - 1)
        );
    }
}
