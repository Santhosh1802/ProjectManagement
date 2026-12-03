package com.Santhosh1802.ProjectManagement.tasks.service;

import com.Santhosh1802.ProjectManagement.tasks.dto.request.CreateTaskRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.GetTaskByIdRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.UpdateTaskDetailsRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.UpdateTaskScheduleRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.UpdateTaskStatusRequest;
import com.Santhosh1802.ProjectManagement.projects.dto.response.GetProjectResponse;
import com.Santhosh1802.ProjectManagement.projects.dto.response.ProjectOwnerResponse;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.GetTaskResponse;
import com.Santhosh1802.ProjectManagement.users.dto.response.GetUserResponse;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.tasks.exception.InvalidTaskAssignmentException;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.platform.dto.PageResponse;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectRole;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.Santhosh1802.ProjectManagement.projects.phase.entity.ProjectPhase;
import com.Santhosh1802.ProjectManagement.projects.phase.repository.ProjectPhaseRepository;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskCoAssigneesAddedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskCreatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskStatusChangedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskUpdatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskSubtaskRepository;
import com.Santhosh1802.ProjectManagement.timetracking.repository.TimeEntryRepository;
import com.Santhosh1802.ProjectManagement.workflow.column.entity.ProjectWorkflowColumn;
import com.Santhosh1802.ProjectManagement.workflow.column.repository.ProjectWorkflowColumnRepository;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService taskDependencyService;
    private final TaskSubtaskRepository taskSubtaskRepository;
    private final ProjectPhaseRepository projectPhaseRepository;
    private final ProjectWorkflowColumnRepository workflowColumnRepository;
    private final TimeEntryRepository timeEntryRepository;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher
    ) {
        this(taskRepository, projectRepository, projectMemberRepository, userRepository, eventPublisher, null, null, null, null, null);
    }

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService taskDependencyService
    ) {
        this(taskRepository, projectRepository, projectMemberRepository, userRepository, eventPublisher, taskDependencyService, null, null, null, null);
    }

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService taskDependencyService,
            @Autowired(required = false) TaskSubtaskRepository taskSubtaskRepository
    ) {
        this(taskRepository, projectRepository, projectMemberRepository, userRepository, eventPublisher, taskDependencyService, taskSubtaskRepository, null, null, null);
    }

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService taskDependencyService,
            @Autowired(required = false) TaskSubtaskRepository taskSubtaskRepository,
            @Autowired(required = false) ProjectPhaseRepository projectPhaseRepository
    ) {
        this(taskRepository, projectRepository, projectMemberRepository, userRepository, eventPublisher, taskDependencyService, taskSubtaskRepository, projectPhaseRepository, null, null);
    }

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService taskDependencyService,
            @Autowired(required = false) TaskSubtaskRepository taskSubtaskRepository,
            @Autowired(required = false) ProjectPhaseRepository projectPhaseRepository,
            @Autowired(required = false) ProjectWorkflowColumnRepository workflowColumnRepository
    ) {
        this(taskRepository, projectRepository, projectMemberRepository, userRepository, eventPublisher, taskDependencyService, taskSubtaskRepository, projectPhaseRepository, workflowColumnRepository, null);
    }

    @Autowired
    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService taskDependencyService,
            @Autowired(required = false) TaskSubtaskRepository taskSubtaskRepository,
            @Autowired(required = false) ProjectPhaseRepository projectPhaseRepository,
            @Autowired(required = false) ProjectWorkflowColumnRepository workflowColumnRepository,
            @Autowired(required = false) TimeEntryRepository timeEntryRepository
    ) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.taskDependencyService = taskDependencyService;
        this.taskSubtaskRepository = taskSubtaskRepository;
        this.projectPhaseRepository = projectPhaseRepository;
        this.workflowColumnRepository = workflowColumnRepository;
        this.timeEntryRepository = timeEntryRepository;
    }


    private GetUserResponse toUserResponse(User user) {
        if (user == null) {
            return null;
        }
        return new GetUserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getUserRole(),
                user.getIsActive(),
                user.getEmailVerified(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getLastLoginAt()
        );
    }

    private List<GetUserResponse> buildAssigneesResponse(Task task) {
        Map<UUID, GetUserResponse> ordered = new LinkedHashMap<>();
        if (task.getAssignedTo() != null) {
            GetUserResponse primary = toUserResponse(task.getAssignedTo());
            ordered.put(primary.getId(), primary);
        }
        try {
            if (task.getAssignees() != null) {
                for (User co : task.getAssignees()) {
                    if (co != null && !ordered.containsKey(co.getId())) {
                        ordered.put(co.getId(), toUserResponse(co));
                    }
                }
            }
        } catch (Exception ignored) {
            // Safe fallback if assignees collection is uninitialized
        }
        return new ArrayList<>(ordered.values());
    }

    /**
     * Converts a Task entity's project into a GetProjectResponse.
     *
     * @param task task containing the project
     * @return project information
     */
    private GetProjectResponse getProjectResponse(Task task) {
        if (task == null || task.getProject() == null) {
            return null;
        }
        Project project = task.getProject();
        ProjectOwnerResponse ownerResponse = project.getOwner() != null
                ? new ProjectOwnerResponse(
                        project.getOwner().getId(),
                        project.getOwner().getFirstName(),
                        project.getOwner().getLastName(),
                        project.getOwner().getEmail()
                )
                : null;
        UUID wsId = null;
        String wsName = null;
        try {
            if (project.getWorkspace() != null) {
                wsId = project.getWorkspace().getId();
                wsName = project.getWorkspace().getName();
            }
        } catch (Exception ignored) {
            // Safe fallback if lazy workspace proxy cannot be initialized
        }
        return new GetProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getProjectStatus(),
                project.getStartDate(),
                project.getDueDate(),
                ownerResponse,
                project.getCreatedAt(),
                project.getUpdatedAt(),
                wsId,
                wsName,
                project.getBudgetAmount(),
                project.getBudgetCurrency() != null ? project.getBudgetCurrency() : "USD",
                project.getDefaultHourlyRate(),
                project.getBudgetAlertThreshold() != null ? project.getBudgetAlertThreshold() : 80
        );
    }

    /**
     * Converts a Task entity into a GetTaskResponse.
     *
     * @param task task entity
     * @return task response
     */
    private GetTaskResponse returnGetTaskResponse(Task task) {
        long subtaskCount = 0L;
        long completedSubtaskCount = 0L;
        if (taskSubtaskRepository != null && task.getId() != null) {
            subtaskCount = taskSubtaskRepository.countByTaskId(task.getId());
            if (subtaskCount > 0) {
                completedSubtaskCount = taskSubtaskRepository.countByTaskIdAndCompletedTrue(task.getId());
            }
        }
        long loggedMinutes = (timeEntryRepository != null && task.getId() != null)
                ? timeEntryRepository.sumLoggedMinutesByTaskId(task.getId())
                : 0L;
        return returnGetTaskResponse(task, subtaskCount, completedSubtaskCount, loggedMinutes);
    }

    private GetTaskResponse returnGetTaskResponse(
            Task task,
            long subtaskCount,
            long completedSubtaskCount,
            long loggedMinutes
    ) {
        GetProjectResponse projectResponse = getProjectResponse(task);
        GetUserResponse assignedToResponse = toUserResponse(task.getAssignedTo());
        GetUserResponse createdByResponse = toUserResponse(task.getCreatedBy());
        List<GetUserResponse> assignees = buildAssigneesResponse(task);

        UUID phaseId = null;
        String phaseName = null;
        String phaseColor = null;
        try {
            ProjectPhase phase = task.getPhase();
            if (phase != null) {
                phaseId = phase.getId();
                phaseName = phase.getName();
                phaseColor = phase.getColor();
            }
        } catch (Exception ignored) {
            // Safe fallback if lazy phase proxy cannot be initialized
        }

        UUID workflowColumnId = null;
        String workflowColumnName = null;
        String workflowColumnColor = null;
        try {
            ProjectWorkflowColumn workflowCol = task.getWorkflowColumn();
            if (workflowCol != null) {
                workflowColumnId = workflowCol.getId();
                workflowColumnName = workflowCol.getName();
                workflowColumnColor = workflowCol.getColor();
            }
        } catch (Exception ignored) {
            // Safe fallback if lazy workflow column proxy cannot be initialized
        }

        return new GetTaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getTaskStatus(),
                task.getTaskPriority(),
                task.getDueDate(),
                projectResponse,
                assignedToResponse,
                createdByResponse,
                task.getCreatedAt(),
                task.getUpdatedAt(),
                assignees,
                subtaskCount,
                completedSubtaskCount,
                task.getStartDate(),
                task.isMilestone(),
                phaseId,
                phaseName,
                phaseColor,
                workflowColumnId,
                workflowColumnName,
                workflowColumnColor,
                task.getEstimatedHours(),
                loggedMinutes
        );
    }


    /**
     * Converts a page of Task entities into a paginated task response.
     *
     * @param taskPage page containing Task entities
     * @return paginated task response
     */
    private PageResponse<GetTaskResponse> createPageResponse(
            Page<Task> taskPage
    ) {
        List<Task> content = taskPage.getContent();
        Map<UUID, long[]> subtaskSummaryMap = new HashMap<>();
        Map<UUID, Long> loggedMinutesMap = new HashMap<>();

        if (!content.isEmpty()) {
            List<UUID> taskIds = content.stream().map(Task::getId).filter(Objects::nonNull).toList();
            if (!taskIds.isEmpty()) {
                if (taskSubtaskRepository != null) {
                    List<Object[]> rows = taskSubtaskRepository.summarizeByTaskIds(taskIds);
                    if (rows != null) {
                        for (Object[] row : rows) {
                            UUID tid = (UUID) row[0];
                            long total = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                            long completed = row[2] != null ? ((Number) row[2]).longValue() : 0L;
                            subtaskSummaryMap.put(tid, new long[]{total, completed});
                        }
                    }
                }
                if (timeEntryRepository != null) {
                    List<Object[]> timeRows = timeEntryRepository.summarizeByTaskIds(taskIds);
                    if (timeRows != null) {
                        for (Object[] row : timeRows) {
                            UUID tid = (UUID) row[0];
                            long logged = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                            loggedMinutesMap.put(tid, logged);
                        }
                    }
                }
            }
        }

        return new PageResponse<>(
                content.stream()
                        .map(task -> {
                            long[] counts = subtaskSummaryMap.getOrDefault(task.getId(), new long[]{0L, 0L});
                            long loggedMinutes = loggedMinutesMap.getOrDefault(task.getId(), 0L);
                            return returnGetTaskResponse(task, counts[0], counts[1], loggedMinutes);
                        })
                        .toList(),
                taskPage.getNumber(),
                taskPage.getSize(),
                taskPage.getTotalElements(),
                taskPage.getTotalPages(),
                taskPage.isFirst(),
                taskPage.isLast()
        );
    }

    private Set<User> resolveTaskAssignees(Project project, User primaryAssignee, List<UUID> requestedAssigneeIds) {
        Set<User> resolved = new LinkedHashSet<>();
        if (primaryAssignee != null) {
            resolved.add(primaryAssignee);
        }
        if (requestedAssigneeIds != null) {
            for (UUID uid : requestedAssigneeIds) {
                if (uid == null) {
                    continue;
                }
                if (primaryAssignee != null && primaryAssignee.getId().equals(uid)) {
                    continue;
                }
                User coAssignee = userRepository.findById(uid)
                        .orElseThrow(() -> new UserNotFoundException("User of id : " + uid + " not found"));
                validateTaskAssignee(project, coAssignee);
                resolved.add(coAssignee);
            }
        }
        return resolved;
    }


    /**
     * Validates that an assigned user is active and belongs to the project (as owner or member).
     *
     * @param project the project containing the task
     * @param assignedTo the user being assigned
     * @throws InvalidTaskAssignmentException if the user is inactive or not part of the project
     */
    private void validateTaskAssignee(Project project, User assignedTo) {
        if (assignedTo == null) {
            return;
        }

        if (Boolean.FALSE.equals(assignedTo.getIsActive())) {
            throw new InvalidTaskAssignmentException(
                    "Cannot assign task to an inactive user (id: " + assignedTo.getId() + ")"
            );
        }

        boolean isOwner = project.getOwner().getId().equals(assignedTo.getId());
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), assignedTo.getId());

        if (!isOwner && !isMember) {
            throw new InvalidTaskAssignmentException(
                    "Assigned user of id: " + assignedTo.getId() + " does not belong to project " + project.getId()
            );
        }
    }

    /**
     * Validates that the task due date conforms to project timeline rules.
     *
     * @param project the project containing the task
     * @param dueDate the proposed task due date
     * @throws IllegalArgumentException if the due date falls outside the project timeline
     */
    private void validateTaskDueDate(Project project, Instant dueDate) {
        if (dueDate == null) {
            return;
        }

        if (project.getStartDate() != null && dueDate.isBefore(project.getStartDate())) {
            throw new IllegalArgumentException(
                    "Task due date cannot be before project start date (" + project.getStartDate() + ")"
            );
        }

        if (project.getDueDate() != null && dueDate.isAfter(project.getDueDate())) {
            throw new IllegalArgumentException(
                    "Task due date cannot be after project due date (" + project.getDueDate() + ")"
            );
        }
    }

    private void validateTaskScheduleDates(Project project, Instant startDate, Instant dueDate) {
        validateTaskDueDate(project, dueDate);
        if (startDate != null) {
            if (project.getStartDate() != null && startDate.isBefore(project.getStartDate())) {
                throw new IllegalArgumentException(
                        "Task start date cannot be before project start date (" + project.getStartDate() + ")"
                );
            }
            if (project.getDueDate() != null && startDate.isAfter(project.getDueDate())) {
                throw new IllegalArgumentException(
                        "Task start date cannot be after project due date (" + project.getDueDate() + ")"
                );
            }
            if (dueDate != null && startDate.isAfter(dueDate)) {
                throw new IllegalArgumentException("Task start date cannot be after task due date");
            }
        }
    }

    private ProjectPhase resolvePhaseForProject(Project project, UUID phaseId) {
        if (phaseId == null || projectPhaseRepository == null) {
            return null;
        }
        return projectPhaseRepository.findByIdAndProjectId(phaseId, project.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Phase of id : " + phaseId + " not found in project " + project.getId()
                ));
    }

    private ProjectWorkflowColumn safeGetWorkflowColumn(Task task) {
        if (task == null) {
            return null;
        }
        try {
            ProjectWorkflowColumn col = task.getWorkflowColumn();
            if (col != null) {
                col.getId();
                return col;
            }
        } catch (Exception ignored) {
            // Safe fallback if lazy proxy is uninitialized
        }
        return null;
    }

    private void applyLifecycleTimestamps(Task task, TaskStatus targetStatus, Instant now) {
        if (task == null || targetStatus == null) {
            return;
        }
        Instant ts = now != null ? now : Instant.now();
        if (targetStatus == TaskStatus.IN_PROGRESS) {
            if (task.getStartedAt() == null) {
                task.setStartedAt(ts);
            }
            task.setCompletedAt(null);
        } else if (targetStatus == TaskStatus.DONE) {
            if (task.getStartedAt() == null) {
                task.setStartedAt(task.getCreatedAt() != null ? task.getCreatedAt() : ts);
            }
            if (task.getCompletedAt() == null) {
                task.setCompletedAt(ts);
            }
        } else {
            task.setCompletedAt(null);
        }
    }

    private ProjectWorkflowColumn resolveWorkflowColumnAndValidateWip(
            Project project,
            UUID requestedColumnId,
            TaskStatus requestedStatus,
            ProjectWorkflowColumn currentColumn
    ) {
        if (workflowColumnRepository == null || project == null || project.getId() == null) {
            return null;
        }

        ProjectWorkflowColumn targetColumn = null;
        if (requestedColumnId != null) {
            targetColumn = workflowColumnRepository.findByIdAndProjectId(requestedColumnId, project.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Workflow column of id : " + requestedColumnId + " not found in project " + project.getId()
                    ));
            if (targetColumn.isArchived()) {
                throw new IllegalArgumentException(
                        "Cannot assign task to archived workflow column '" + targetColumn.getName() + "'"
                );
            }
        } else if (currentColumn != null
                && !currentColumn.isArchived()
                && currentColumn.getProject() != null
                && currentColumn.getProject().getId().equals(project.getId())
                && currentColumn.getStatusCategory() == requestedStatus) {
            targetColumn = currentColumn;
        } else if (requestedStatus != null) {
            targetColumn = workflowColumnRepository
                    .findFirstByProjectIdAndStatusCategoryAndArchivedFalseOrderBySortOrderAscCreatedAtAsc(
                            project.getId(),
                            requestedStatus
                    )
                    .orElse(null);
        }

        if (targetColumn != null
                && targetColumn.isEnforceWipLimit()
                && targetColumn.getWipLimit() != null
                && targetColumn.getWipLimit() > 0) {
            boolean alreadyInTarget = currentColumn != null
                    && Objects.equals(currentColumn.getId(), targetColumn.getId());
            if (!alreadyInTarget) {
                long currentCount = taskRepository.countByWorkflowColumnId(targetColumn.getId());
                if (currentCount >= targetColumn.getWipLimit()) {
                    throw new IllegalArgumentException(
                            "Column '" + targetColumn.getName() + "' has reached its strict WIP limit of "
                                    + targetColumn.getWipLimit() + " task(s). Move or complete an item first."
                    );
                }
            }
        }

        return targetColumn;
    }

    /**
     * Creates a new task.
     *
     * @param createTaskRequest task creation details
     * @return created task
     * @throws ProjectNotFoundException if the project does not exist
     * @throws UserNotFoundException if the assigned user or creator does not exist
     */
    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canManageProject(
        #createTaskRequest.projectId,
        authentication
    )
    """)
    @Transactional
    public GetTaskResponse createTask(
            @P("createTaskRequest")
            CreateTaskRequest createTaskRequest,
            Authentication authentication
    ) {

        Project project = projectRepository
                .findById(createTaskRequest.getProjectId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project of id : "
                                        + createTaskRequest.getProjectId()
                                        + " not found"
                        )
                );

        User assignedTo = userRepository
                .findById(createTaskRequest.getAssignedToId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User of id : "
                                        + createTaskRequest.getAssignedToId()
                                        + " not found"
                        )
                );

        User createdBy = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        validateTaskAssignee(project, assignedTo);
        validateTaskScheduleDates(project, createTaskRequest.getStartDate(), createTaskRequest.getDueDate());

        Set<User> resolvedAssignees = resolveTaskAssignees(project, assignedTo, createTaskRequest.getAssigneeIds());
        ProjectPhase phase = resolvePhaseForProject(project, createTaskRequest.getPhaseId());
        ProjectWorkflowColumn workflowColumn = resolveWorkflowColumnAndValidateWip(
                project,
                createTaskRequest.getWorkflowColumnId(),
                createTaskRequest.getTaskStatus(),
                null
        );
        TaskStatus effectiveStatus = workflowColumn != null
                ? workflowColumn.getStatusCategory()
                : createTaskRequest.getTaskStatus();

        Task task = new Task();

        task.setTitle(createTaskRequest.getTitle());
        task.setDescription(createTaskRequest.getDescription());
        task.setTaskStatus(effectiveStatus);
        task.setTaskPriority(createTaskRequest.getTaskPriority());
        task.setStartDate(createTaskRequest.getStartDate());
        task.setDueDate(createTaskRequest.getDueDate());
        task.setMilestone(Boolean.TRUE.equals(createTaskRequest.getMilestone()));
        task.setEstimatedHours(createTaskRequest.getEstimatedHours());
        applyLifecycleTimestamps(task, effectiveStatus, Instant.now());
        task.setPhase(phase);
        task.setWorkflowColumn(workflowColumn);
        task.setProject(project);
        task.setAssignedTo(assignedTo);
        task.setAssignees(resolvedAssignees);
        task.setCreatedBy(createdBy);

        Task saved = taskRepository.save(task);

        if (eventPublisher != null) {
            eventPublisher.publishEvent(TaskCreatedEvent.of(
                    saved.getId(),
                    project.getId(),
                    createdBy.getId(),
                    assignedTo.getId(),
                    saved.getTitle(),
                    saved.getTaskStatus(),
                    saved.getTaskPriority()
            ));

            List<UUID> coAssigneeIds = resolvedAssignees.stream()
                    .map(User::getId)
                    .filter(uid -> !uid.equals(assignedTo.getId()))
                    .toList();
            if (!coAssigneeIds.isEmpty()) {
                eventPublisher.publishEvent(TaskCoAssigneesAddedEvent.of(
                        saved.getId(),
                        project.getId(),
                        createdBy.getId(),
                        saved.getTitle(),
                        coAssigneeIds
                ));
            }
        }

        return returnGetTaskResponse(saved);
    }

    /**
     * Backward-compatible overload for creating a task without passing Authentication directly.
     * Uses current SecurityContextHolder Authentication, or falls back to project owner / creator.
     */
    @Transactional
    public GetTaskResponse createTask(CreateTaskRequest createTaskRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            return createTask(createTaskRequest, auth);
        }

        Project project = projectRepository
                .findById(createTaskRequest.getProjectId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project of id : "
                                        + createTaskRequest.getProjectId()
                                        + " not found"
                        )
                );

        User assignedTo = userRepository
                .findById(createTaskRequest.getAssignedToId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User of id : "
                                        + createTaskRequest.getAssignedToId()
                                        + " not found"
                        )
                );

        User createdBy = project.getOwner();

        validateTaskAssignee(project, assignedTo);
        validateTaskScheduleDates(project, createTaskRequest.getStartDate(), createTaskRequest.getDueDate());

        Set<User> resolvedAssignees = resolveTaskAssignees(project, assignedTo, createTaskRequest.getAssigneeIds());
        ProjectPhase phase = resolvePhaseForProject(project, createTaskRequest.getPhaseId());
        ProjectWorkflowColumn workflowColumn = resolveWorkflowColumnAndValidateWip(
                project,
                createTaskRequest.getWorkflowColumnId(),
                createTaskRequest.getTaskStatus(),
                null
        );
        TaskStatus effectiveStatus = workflowColumn != null
                ? workflowColumn.getStatusCategory()
                : createTaskRequest.getTaskStatus();

        Task task = new Task();
        task.setTitle(createTaskRequest.getTitle());
        task.setDescription(createTaskRequest.getDescription());
        task.setTaskStatus(effectiveStatus);
        task.setTaskPriority(createTaskRequest.getTaskPriority());
        task.setStartDate(createTaskRequest.getStartDate());
        task.setDueDate(createTaskRequest.getDueDate());
        task.setMilestone(Boolean.TRUE.equals(createTaskRequest.getMilestone()));
        task.setEstimatedHours(createTaskRequest.getEstimatedHours());
        applyLifecycleTimestamps(task, effectiveStatus, Instant.now());
        task.setPhase(phase);
        task.setWorkflowColumn(workflowColumn);
        task.setProject(project);
        task.setAssignedTo(assignedTo);
        task.setAssignees(resolvedAssignees);
        task.setCreatedBy(createdBy);

        Task saved = taskRepository.save(task);

        if (eventPublisher != null) {
            eventPublisher.publishEvent(TaskCreatedEvent.of(
                    saved.getId(),
                    project.getId(),
                    createdBy.getId(),
                    assignedTo.getId(),
                    saved.getTitle(),
                    saved.getTaskStatus(),
                    saved.getTaskPriority()
            ));

            List<UUID> coAssigneeIds = resolvedAssignees.stream()
                    .map(User::getId)
                    .filter(uid -> !uid.equals(assignedTo.getId()))
                    .toList();
            if (!coAssigneeIds.isEmpty()) {
                eventPublisher.publishEvent(TaskCoAssigneesAddedEvent.of(
                        saved.getId(),
                        project.getId(),
                        createdBy.getId(),
                        saved.getTitle(),
                        coAssigneeIds
                ));
            }
        }

        return returnGetTaskResponse(saved);
    }


    /**
     * Retrieves a task by its ID.
     *
     * @param getTaskByIdRequest request containing task ID
     * @return task details
     * @throws TaskNotFoundException if the task does not exist
     */
    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canViewTask(
        #getTaskByIdRequest.id,
        authentication
    )
    """)
    public GetTaskResponse getTaskById(
            @P("getTaskByIdRequest")
            GetTaskByIdRequest getTaskByIdRequest
    ) {

        Task task = taskRepository
                .findById(getTaskByIdRequest.getId())
                .orElseThrow(() ->
                        new TaskNotFoundException(
                                "Task of id : "
                                        + getTaskByIdRequest.getId()
                                        + " not found"
                        )
                );

        return returnGetTaskResponse(task);
    }


    /**
     * Retrieves all tasks using pagination.
     *
     * @param page zero-based page number
     * @param size number of tasks per page
     * @return paginated task response
     */
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<GetTaskResponse> getAllTasks(
            int page,
            int size
    ) {

        Page<Task> tasks = taskRepository.findAll(
                PageRequest.of(page, size)
        );

        return createPageResponse(tasks);
    }


    /**
     * Retrieves all tasks belonging to a project using pagination.
     *
     * @param getTaskByIdRequest request containing project ID
     * @param page zero-based page number
     * @param size number of tasks per page
     * @return paginated task response
     * @throws ProjectNotFoundException if the project does not exist
     */
    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canViewProjectTasks(
        #getTaskByIdRequest.id,
        authentication
    )
    """)
    public PageResponse<GetTaskResponse> getTasksByProject(
            @P("getTaskByIdRequest")
            GetTaskByIdRequest getTaskByIdRequest,
            int page,
            int size,
            Authentication authentication
    ) {

        Project project = projectRepository
                .findById(getTaskByIdRequest.getId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project of id : "
                                        + getTaskByIdRequest.getId()
                                        + " not found"
                        )
                );

        String email = authentication.getName();
        boolean isAdmin = com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil.isAdmin(authentication);
        boolean isOwner = project.getOwner() != null
                && email.equalsIgnoreCase(project.getOwner().getEmail());
        boolean isManager = projectMemberRepository
                .existsByProjectIdAndUserEmailAndProjectRole(
                        project.getId(),
                        email,
                        ProjectRole.MANAGER
                );

        Page<Task> tasks;
        if (isAdmin || isOwner || isManager) {
            tasks = taskRepository.findByProject(
                    project,
                    PageRequest.of(page, size)
            );
        } else {
            User currentUser = userRepository.findByEmail(email)
                    .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
            Page<Task> anyAssigned = taskRepository.findByProjectAndAnyAssignee(
                    project,
                    currentUser,
                    PageRequest.of(page, size)
            );
            tasks = anyAssigned != null
                    ? anyAssigned
                    : taskRepository.findByProjectAndAssignedTo(
                            project,
                            currentUser,
                            PageRequest.of(page, size)
                    );
        }

        return createPageResponse(tasks);
    }

    /**
     * Backward-compatible overload for retrieving project tasks without passing Authentication directly.
     * Uses current SecurityContextHolder Authentication, or defaults to all tasks in project.
     */
    public PageResponse<GetTaskResponse> getTasksByProject(
            GetTaskByIdRequest getTaskByIdRequest,
            int page,
            int size
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            return getTasksByProject(getTaskByIdRequest, page, size, auth);
        }

        Project project = projectRepository
                .findById(getTaskByIdRequest.getId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project of id : "
                                        + getTaskByIdRequest.getId()
                                        + " not found"
                        )
                );

        Page<Task> tasks = taskRepository.findByProject(
                project,
                PageRequest.of(page, size)
        );

        return createPageResponse(tasks);
    }


    /**
     * Retrieves tasks assigned to a user using pagination.
     *
     * @param getTaskByIdRequest request containing user ID
     * @param page zero-based page number
     * @param size number of tasks per page
     * @return paginated task response
     * @throws UserNotFoundException if the user does not exist
     */
    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canViewAssignedTasks(
        #getTaskByIdRequest.id,
        authentication
    )
    """)
    public PageResponse<GetTaskResponse> getTasksAssignedToUser(
            @P("getTaskByIdRequest")
            GetTaskByIdRequest getTaskByIdRequest,
            int page,
            int size
    ) {

        User user = userRepository
                .findById(getTaskByIdRequest.getId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User of id : "
                                        + getTaskByIdRequest.getId()
                                        + " not found"
                        )
                );

        Page<Task> anyAssigned = taskRepository.findByAnyAssignee(
                user,
                PageRequest.of(page, size)
        );
        Page<Task> tasks = anyAssigned != null
                ? anyAssigned
                : taskRepository.findByAssignedTo(
                        user,
                        PageRequest.of(page, size)
                );

        return createPageResponse(tasks);
    }


    /**
     * Retrieves tasks created by a user using pagination.
     *
     * @param getTaskByIdRequest request containing user ID
     * @param page zero-based page number
     * @param size number of tasks per page
     * @return paginated task response
     * @throws UserNotFoundException if the user does not exist
     */
    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canViewCreatedTasks(
        #getTaskByIdRequest.id,
        authentication
    )
    """)
    public PageResponse<GetTaskResponse> getTasksCreatedByUser(
            @P("getTaskByIdRequest")
            GetTaskByIdRequest getTaskByIdRequest,
            int page,
            int size
    ) {

        User user = userRepository
                .findById(getTaskByIdRequest.getId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User of id : "
                                        + getTaskByIdRequest.getId()
                                        + " not found"
                        )
                );

        Page<Task> tasks = taskRepository.findByCreatedBy(
                user,
                PageRequest.of(page, size)
        );

        return createPageResponse(tasks);
    }


    /**
     * Updates the complete details of an existing task.
     *
     * @param updateTaskDetailsRequest updated task details
     * @return updated task
     * @throws TaskNotFoundException if the task does not exist
     * @throws ProjectNotFoundException if the project does not exist
     * @throws UserNotFoundException if the assigned user or creator does not exist
     */

    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canManageTask(
        #updateTaskDetailsRequest.id,
        authentication
    )
    """)
    @Transactional
    public GetTaskResponse updateTaskDetails(
            @P("updateTaskDetailsRequest")
            UpdateTaskDetailsRequest updateTaskDetailsRequest
    ) {

        Task task = taskRepository
                .findById(updateTaskDetailsRequest.getId())
                .orElseThrow(() ->
                        new TaskNotFoundException(
                                "Task of id : "
                                        + updateTaskDetailsRequest.getId()
                                        + " not found"
                        )
                );

        Project project = projectRepository
                .findById(updateTaskDetailsRequest.getProjectId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project of id : "
                                        + updateTaskDetailsRequest.getProjectId()
                                        + " not found"
                        )
                );

        User assignedTo = userRepository
                .findById(updateTaskDetailsRequest.getAssignedToId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User of id : "
                                        + updateTaskDetailsRequest.getAssignedToId()
                                        + " not found"
                        )
                );

        User createdBy = userRepository
                .findById(updateTaskDetailsRequest.getCreatedById())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User of id : "
                                        + updateTaskDetailsRequest.getCreatedById()
                                        + " not found"
                        )
                );

        validateTaskAssignee(project, assignedTo);

        Instant effectiveStartDate = Boolean.TRUE.equals(updateTaskDetailsRequest.getClearStartDate())
                ? null
                : (updateTaskDetailsRequest.getStartDate() != null
                        ? updateTaskDetailsRequest.getStartDate()
                        : task.getStartDate());
        boolean effectiveMilestone = updateTaskDetailsRequest.getMilestone() != null
                ? Boolean.TRUE.equals(updateTaskDetailsRequest.getMilestone())
                : task.isMilestone();

        ProjectPhase effectivePhase = null;
        if (!Boolean.TRUE.equals(updateTaskDetailsRequest.getClearPhase())) {
            if (updateTaskDetailsRequest.getPhaseId() != null) {
                effectivePhase = resolvePhaseForProject(project, updateTaskDetailsRequest.getPhaseId());
            } else if (task.getPhase() != null
                    && task.getProject() != null
                    && task.getProject().getId().equals(project.getId())) {
                effectivePhase = task.getPhase();
            }
        }

        validateTaskScheduleDates(project, effectiveStartDate, updateTaskDetailsRequest.getDueDate());

        Set<UUID> previousAssigneeIds = new HashSet<>();
        if (task.getAssignedTo() != null) {
            previousAssigneeIds.add(task.getAssignedTo().getId());
        }
        try {
            if (task.getAssignees() != null) {
                for (User existingCo : task.getAssignees()) {
                    if (existingCo != null) {
                        previousAssigneeIds.add(existingCo.getId());
                    }
                }
            }
        } catch (Exception ignored) {
            // Safe fallback if assignees collection is uninitialized
        }

        List<UUID> effectiveAssigneeIds = updateTaskDetailsRequest.getAssigneeIds() != null
                ? updateTaskDetailsRequest.getAssigneeIds()
                : new ArrayList<>(previousAssigneeIds);
        Set<User> resolvedAssignees = resolveTaskAssignees(project, assignedTo, effectiveAssigneeIds);

        ProjectWorkflowColumn currentCol = safeGetWorkflowColumn(task);
        ProjectWorkflowColumn effectiveColumn = resolveWorkflowColumnAndValidateWip(
                project,
                updateTaskDetailsRequest.getWorkflowColumnId(),
                updateTaskDetailsRequest.getTaskStatus(),
                currentCol
        );
        TaskStatus effectiveStatus = effectiveColumn != null
                ? effectiveColumn.getStatusCategory()
                : updateTaskDetailsRequest.getTaskStatus();

        if (taskDependencyService != null && effectiveStatus != task.getTaskStatus()) {
            taskDependencyService.validateTaskStatusTransition(task.getId(), effectiveStatus);
        }

        BigDecimal effectiveEstimatedHours = Boolean.TRUE.equals(updateTaskDetailsRequest.getClearEstimatedHours())
                ? null
                : (updateTaskDetailsRequest.getEstimatedHours() != null
                        ? updateTaskDetailsRequest.getEstimatedHours()
                        : task.getEstimatedHours());

        task.setTitle(updateTaskDetailsRequest.getTitle());
        task.setDescription(updateTaskDetailsRequest.getDescription());
        task.setTaskStatus(effectiveStatus);
        task.setTaskPriority(updateTaskDetailsRequest.getTaskPriority());
        task.setStartDate(effectiveStartDate);
        task.setDueDate(updateTaskDetailsRequest.getDueDate());
        task.setMilestone(effectiveMilestone);
        task.setEstimatedHours(effectiveEstimatedHours);
        applyLifecycleTimestamps(task, effectiveStatus, Instant.now());
        task.setPhase(effectivePhase);
        task.setWorkflowColumn(effectiveColumn);
        task.setProject(project);
        task.setAssignedTo(assignedTo);
        task.setAssignees(resolvedAssignees);
        task.setCreatedBy(createdBy);

        taskRepository.save(task);

        if (eventPublisher != null) {
            eventPublisher.publishEvent(TaskUpdatedEvent.of(
                    task.getId(),
                    project.getId(),
                    createdBy.getId(),
                    task.getTitle(),
                    task.getTaskStatus(),
                    task.getTaskPriority(),
                    assignedTo.getId(),
                    task.getDueDate()
            ));

            List<UUID> newlyAddedCoAssignees = resolvedAssignees.stream()
                    .map(User::getId)
                    .filter(uid -> !uid.equals(assignedTo.getId()) && !previousAssigneeIds.contains(uid))
                    .toList();
            if (!newlyAddedCoAssignees.isEmpty()) {
                UUID actorId = createdBy.getId();
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                    actorId = userRepository.findByEmail(auth.getName()).map(User::getId).orElse(actorId);
                }
                eventPublisher.publishEvent(TaskCoAssigneesAddedEvent.of(
                        task.getId(),
                        project.getId(),
                        actorId,
                        task.getTitle(),
                        newlyAddedCoAssignees
                ));
            }
        }

        return returnGetTaskResponse(task);
    }

    /**
     * Updates schedule fields (start date, due date, milestone flag, phase) on a task
     * from Gantt / timeline interactions.
     */
    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canManageTask(#taskId, authentication)
    or @taskAuthorization.canUpdateStatus(#taskId, authentication)
    """)
    @Transactional
    public GetTaskResponse updateTaskSchedule(
            @P("taskId") UUID taskId,
            UpdateTaskScheduleRequest request
    ) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task of id : " + taskId + " not found"));

        Project project = task.getProject();

        Instant effectiveStartDate = Boolean.TRUE.equals(request.getClearStartDate())
                ? null
                : (request.getStartDate() != null ? request.getStartDate() : task.getStartDate());

        Instant effectiveDueDate = Boolean.TRUE.equals(request.getClearDueDate())
                ? null
                : (request.getDueDate() != null ? request.getDueDate() : task.getDueDate());

        boolean effectiveMilestone = request.getMilestone() != null
                ? Boolean.TRUE.equals(request.getMilestone())
                : task.isMilestone();

        if (effectiveMilestone && effectiveDueDate != null && effectiveStartDate == null) {
            effectiveStartDate = effectiveDueDate;
        }

        ProjectPhase effectivePhase = task.getPhase();
        if (Boolean.TRUE.equals(request.getClearPhase())) {
            effectivePhase = null;
        } else if (request.getPhaseId() != null) {
            effectivePhase = resolvePhaseForProject(project, request.getPhaseId());
        }

        validateTaskScheduleDates(project, effectiveStartDate, effectiveDueDate);

        task.setStartDate(effectiveStartDate);
        task.setDueDate(effectiveDueDate);
        task.setMilestone(effectiveMilestone);
        task.setPhase(effectivePhase);

        Task saved = taskRepository.save(task);

        if (eventPublisher != null) {
            UUID actorId = task.getCreatedBy() != null ? task.getCreatedBy().getId() : null;
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                actorId = userRepository.findByEmail(auth.getName()).map(User::getId).orElse(actorId);
            }
            eventPublisher.publishEvent(TaskUpdatedEvent.of(
                    saved.getId(),
                    project != null ? project.getId() : null,
                    actorId,
                    saved.getTitle(),
                    saved.getTaskStatus(),
                    saved.getTaskPriority(),
                    saved.getAssignedTo() != null ? saved.getAssignedTo().getId() : null,
                    saved.getDueDate()
            ));
        }

        return returnGetTaskResponse(saved);
    }


    /**
     * Updates the status of an existing task.
     *
     * @param updateTaskStatusRequest request containing task ID and new status
     * @return updated task
     * @throws TaskNotFoundException if the task does not exist
     */
    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canUpdateStatus(
        #updateTaskStatusRequest.id,
        authentication
    )
    """)
    @Transactional
    public GetTaskResponse updateTaskStatus(
            @P("updateTaskStatusRequest")
            UpdateTaskStatusRequest updateTaskStatusRequest
    ) {

        Task task = taskRepository
                .findById(updateTaskStatusRequest.getId())
                .orElseThrow(() ->
                        new TaskNotFoundException(
                                "Task of id : "
                                        + updateTaskStatusRequest.getId()
                                        + " not found"
                        )
                );

        ProjectWorkflowColumn previousCol = safeGetWorkflowColumn(task);
        UUID previousColId = previousCol != null ? previousCol.getId() : null;
        String previousColName = previousCol != null ? previousCol.getName() : null;

        ProjectWorkflowColumn targetCol = resolveWorkflowColumnAndValidateWip(
                task.getProject(),
                updateTaskStatusRequest.getWorkflowColumnId(),
                updateTaskStatusRequest.getStatus(),
                previousCol
        );
        TaskStatus effectiveStatus = targetCol != null
                ? targetCol.getStatusCategory()
                : updateTaskStatusRequest.getStatus();

        if (taskDependencyService != null) {
            taskDependencyService.validateTaskStatusTransition(task.getId(), effectiveStatus);
        }

        TaskStatus previousStatus = task.getTaskStatus();
        task.setTaskStatus(effectiveStatus);
        task.setWorkflowColumn(targetCol);
        applyLifecycleTimestamps(task, effectiveStatus, Instant.now());

        taskRepository.save(task);

        UUID newColId = targetCol != null ? targetCol.getId() : null;
        String newColName = targetCol != null ? targetCol.getName() : null;

        if (eventPublisher != null && (previousStatus != effectiveStatus || !Objects.equals(previousColId, newColId))) {
            UUID actorId = null;
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                actorId = userRepository.findByEmail(auth.getName()).map(User::getId).orElse(null);
            }
            if (actorId == null && task.getCreatedBy() != null) {
                actorId = task.getCreatedBy().getId();
            }

            eventPublisher.publishEvent(TaskStatusChangedEvent.of(
                    task.getId(),
                    task.getProject() != null ? task.getProject().getId() : null,
                    actorId,
                    previousStatus,
                    effectiveStatus,
                    previousColName,
                    newColName
            ));
        }


        return returnGetTaskResponse(task);
    }


    /**
     * Deletes a task by its ID.
     *
     * @param getTaskByIdRequest request containing task ID
     * @return true when the task is successfully deleted
     * @throws TaskNotFoundException if the task does not exist
     */
    @PreAuthorize("""
    hasRole('ADMIN')
    or @taskAuthorization.canManageTask(
        #getTaskByIdRequest.id,
        authentication
    )
    """)
    @Transactional
    public boolean deleteTask(
            GetTaskByIdRequest getTaskByIdRequest
    ) {

        Task task = taskRepository
                .findById(getTaskByIdRequest.getId())
                .orElseThrow(() ->
                        new TaskNotFoundException(
                                "Task of id : "
                                        + getTaskByIdRequest.getId()
                                        + " not found"
                        )
                );

        taskRepository.delete(task);

        return true;
    }

    /**
     * Advanced multi-factor task search and filtering.
     * Enforces accessibility rules based on the user's role and project memberships.
     */
    public PageResponse<GetTaskResponse> searchTasks(
            com.Santhosh1802.ProjectManagement.tasks.dto.request.TaskSearchRequest request,
            Authentication authentication
    ) {
        return searchTasks(request, authentication, null);
    }

    public PageResponse<GetTaskResponse> searchTasks(
            com.Santhosh1802.ProjectManagement.tasks.dto.request.TaskSearchRequest request,
            Authentication authentication,
            UUID workspaceId
    ) {
        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        boolean isAdmin = com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil.isAdmin(authentication);

        // Determine accessible project IDs
        Set<UUID> accessibleProjectIds = new HashSet<>();
        if (!isAdmin) {
            List<Project> owned = projectRepository.findProjectsByOwner(currentUser);
            for (Project p : owned) {
                accessibleProjectIds.add(p.getId());
            }
            List<ProjectMember> memberships = projectMemberRepository.findByUserId(
                    currentUser.getId(), org.springframework.data.domain.Pageable.unpaged()
            ).getContent();
            for (ProjectMember m : memberships) {
                if (m.getProject() != null) {
                    accessibleProjectIds.add(m.getProject().getId());
                }
            }
            if (accessibleProjectIds.isEmpty()) {
                return new PageResponse<>(Collections.emptyList(), 0, request.getSize(), 0, 0, true, true);
            }
        }

        // Validate and build Sort
        String sortByField = "createdAt";
        if (request.getSortBy() != null) {
            switch (request.getSortBy()) {
                case "title", "taskStatus", "taskPriority", "dueDate", "createdAt", "updatedAt" ->
                        sortByField = request.getSortBy();
            }
        }
        org.springframework.data.domain.Sort.Direction direction =
                "asc".equalsIgnoreCase(request.getSortOrder())
                        ? org.springframework.data.domain.Sort.Direction.ASC
                        : org.springframework.data.domain.Sort.Direction.DESC;

        org.springframework.data.domain.Pageable pageable =
                PageRequest.of(request.getPage(), request.getSize(), org.springframework.data.domain.Sort.by(direction, sortByField));

        org.springframework.data.jpa.domain.Specification<Task> spec = (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();

            // Project accessibility
            if (!isAdmin) {
                predicates.add(root.get("project").get("id").in(accessibleProjectIds));
            }

            // Workspace tenant scoping
            if (workspaceId != null) {
                predicates.add(cb.equal(root.get("project").get("workspace").get("id"), workspaceId));
            }

            // Keyword filter
            if (request.getKeyword() != null && !request.getKeyword().isBlank()) {
                String kw = "%" + request.getKeyword().trim().toLowerCase() + "%";
                jakarta.persistence.criteria.Predicate titleLike = cb.like(cb.lower(root.get("title")), kw);
                jakarta.persistence.criteria.Predicate descLike = cb.like(cb.lower(root.get("description")), kw);
                predicates.add(cb.or(titleLike, descLike));
            }

            // Status filter
            if (request.getStatuses() != null && !request.getStatuses().isEmpty()) {
                predicates.add(root.get("taskStatus").in(request.getStatuses()));
            }

            // Priority filter
            if (request.getPriorities() != null && !request.getPriorities().isEmpty()) {
                predicates.add(root.get("taskPriority").in(request.getPriorities()));
            }

            // Project IDs filter
            if (request.getProjectIds() != null && !request.getProjectIds().isEmpty()) {
                predicates.add(root.get("project").get("id").in(request.getProjectIds()));
            }

            // Workflow column filter
            if (request.getWorkflowColumnId() != null) {
                predicates.add(cb.equal(root.get("workflowColumn").get("id"), request.getWorkflowColumnId()));
            }

            // Assignee filter (matches primary assignee or co-assignees)
            if (Boolean.TRUE.equals(request.getUnassigned())) {
                predicates.add(cb.isNull(root.get("assignedTo")));
            } else if (request.getAssignedToId() != null) {
                jakarta.persistence.criteria.Subquery<UUID> coAssigneeSubquery = query.subquery(UUID.class);
                jakarta.persistence.criteria.Root<Task> subRoot = coAssigneeSubquery.from(Task.class);
                jakarta.persistence.criteria.Join<Task, User> subJoin = subRoot.join("assignees");
                coAssigneeSubquery.select(subRoot.get("id"))
                        .where(
                                cb.equal(subRoot.get("id"), root.get("id")),
                                cb.equal(subJoin.get("id"), request.getAssignedToId())
                        );
                predicates.add(cb.or(
                        cb.equal(root.get("assignedTo").get("id"), request.getAssignedToId()),
                        cb.exists(coAssigneeSubquery)
                ));
            }

            // Creator filter
            if (request.getCreatedById() != null) {
                predicates.add(cb.equal(root.get("createdBy").get("id"), request.getCreatedById()));
            }

            // Overdue filter
            if (Boolean.TRUE.equals(request.getOverdue())) {
                predicates.add(cb.isNotNull(root.get("dueDate")));
                predicates.add(cb.lessThan(root.get("dueDate"), Instant.now()));
                predicates.add(root.get("taskStatus").in(
                        com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus.DONE,
                        com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus.CANCELLED
                ).not());
            }

            // Due date range
            if (request.getDueAfter() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dueDate"), request.getDueAfter()));
            }
            if (request.getDueBefore() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dueDate"), request.getDueBefore()));
            }

            // Created date range
            if (request.getCreatedAfter() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), request.getCreatedAfter()));
            }
            if (request.getCreatedBefore() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), request.getCreatedBefore()));
            }

            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        Page<Task> taskPage = taskRepository.findAll(spec, pageable);
        return createPageResponse(taskPage);
    }
}
