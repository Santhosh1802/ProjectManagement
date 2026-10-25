package com.Santhosh1802.ProjectManagement.service;

import com.Santhosh1802.ProjectManagement.dto.request.task.CreateTaskRequest;
import com.Santhosh1802.ProjectManagement.dto.request.task.GetTaskByIdRequest;
import com.Santhosh1802.ProjectManagement.dto.request.task.UpdateTaskDetailsRequest;
import com.Santhosh1802.ProjectManagement.dto.request.task.UpdateTaskStatusRequest;
import com.Santhosh1802.ProjectManagement.dto.response.project.GetProjectResponse;
import com.Santhosh1802.ProjectManagement.dto.response.project.ProjectOwnerResponse;
import com.Santhosh1802.ProjectManagement.dto.response.task.GetTaskResponse;
import com.Santhosh1802.ProjectManagement.dto.response.user.GetUserResponse;
import com.Santhosh1802.ProjectManagement.entity.Project;
import com.Santhosh1802.ProjectManagement.entity.Task;
import com.Santhosh1802.ProjectManagement.entity.User;
import com.Santhosh1802.ProjectManagement.exception.project.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.exception.task.InvalidTaskAssignmentException;
import com.Santhosh1802.ProjectManagement.exception.task.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.exception.user.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.util.PageResponse;
import com.Santhosh1802.ProjectManagement.util.ProjectRole;
import com.Santhosh1802.ProjectManagement.util.TaskStatus;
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
import com.Santhosh1802.ProjectManagement.tasks.event.TaskCreatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskStatusChangedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskUpdatedEvent;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService taskDependencyService;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher
    ) {
        this(taskRepository, projectRepository, projectMemberRepository, userRepository, eventPublisher, null);
    }

    @Autowired
    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService taskDependencyService
    ) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.taskDependencyService = taskDependencyService;
    }


    /**
     * Converts a Task entity's creator into a GetUserResponse.
     *
     * @param task task containing the creator
     * @return creator information
     */
    private GetUserResponse getCreatedByResponse(Task task) {

        User createdBy = task.getCreatedBy();

        return new GetUserResponse(
                createdBy.getId(),
                createdBy.getFirstName(),
                createdBy.getLastName(),
                createdBy.getEmail(),
                createdBy.getUserRole(),
                createdBy.getIsActive(),
                createdBy.getEmailVerified(),
                createdBy.getCreatedAt(),
                createdBy.getUpdatedAt(),
                createdBy.getLastLoginAt()
        );
    }


    /**
     * Converts a Task entity's assigned user into a GetUserResponse.
     *
     * @param task task containing the assigned user
     * @return assigned user information
     */
    private GetUserResponse getAssignedToResponse(Task task) {

        User assignedTo = task.getAssignedTo();

        return new GetUserResponse(
                assignedTo.getId(),
                assignedTo.getFirstName(),
                assignedTo.getLastName(),
                assignedTo.getEmail(),
                assignedTo.getUserRole(),
                assignedTo.getIsActive(),
                assignedTo.getEmailVerified(),
                assignedTo.getCreatedAt(),
                assignedTo.getUpdatedAt(),
                assignedTo.getLastLoginAt()
        );
    }


    /**
     * Converts a Task entity's project into a GetProjectResponse.
     *
     * @param task task containing the project
     * @return project information
     */
    private GetProjectResponse getProjectResponse(Task task) {

        Project project = task.getProject();

        return new GetProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getProjectStatus(),
                project.getStartDate(),
                project.getDueDate(),
                new ProjectOwnerResponse(
                        project.getOwner().getId(),
                        project.getOwner().getFirstName(),
                        project.getOwner().getLastName(),
                        project.getOwner().getEmail()
                ),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }


    /**
     * Converts a Task entity into a GetTaskResponse.
     *
     * @param task task entity
     * @return task response
     */
    private GetTaskResponse returnGetTaskResponse(Task task) {

        GetProjectResponse projectResponse = getProjectResponse(task);
        GetUserResponse assignedToResponse = getAssignedToResponse(task);
        GetUserResponse createdByResponse = getCreatedByResponse(task);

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
                task.getUpdatedAt()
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

        return new PageResponse<>(
                taskPage.getContent()
                        .stream()
                        .map(this::returnGetTaskResponse)
                        .toList(),
                taskPage.getNumber(),
                taskPage.getSize(),
                taskPage.getTotalElements(),
                taskPage.getTotalPages(),
                taskPage.isFirst(),
                taskPage.isLast()
        );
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
        validateTaskDueDate(project, createTaskRequest.getDueDate());

        Task task = new Task();

        task.setTitle(createTaskRequest.getTitle());
        task.setDescription(createTaskRequest.getDescription());
        task.setTaskStatus(createTaskRequest.getTaskStatus());
        task.setTaskPriority(createTaskRequest.getTaskPriority());
        task.setDueDate(createTaskRequest.getDueDate());
        task.setProject(project);
        task.setAssignedTo(assignedTo);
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
        validateTaskDueDate(project, createTaskRequest.getDueDate());

        Task task = new Task();
        task.setTitle(createTaskRequest.getTitle());
        task.setDescription(createTaskRequest.getDescription());
        task.setTaskStatus(createTaskRequest.getTaskStatus());
        task.setTaskPriority(createTaskRequest.getTaskPriority());
        task.setDueDate(createTaskRequest.getDueDate());
        task.setProject(project);
        task.setAssignedTo(assignedTo);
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
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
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
            tasks = taskRepository.findByProjectAndAssignedTo(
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

        Page<Task> tasks = taskRepository.findByAssignedTo(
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
        validateTaskDueDate(project, updateTaskDetailsRequest.getDueDate());

        task.setTitle(updateTaskDetailsRequest.getTitle());
        task.setDescription(updateTaskDetailsRequest.getDescription());
        task.setTaskStatus(updateTaskDetailsRequest.getTaskStatus());
        task.setTaskPriority(updateTaskDetailsRequest.getTaskPriority());
        task.setDueDate(updateTaskDetailsRequest.getDueDate());
        task.setProject(project);
        task.setAssignedTo(assignedTo);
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
        }

        return returnGetTaskResponse(task);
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

        if (taskDependencyService != null) {
            taskDependencyService.validateTaskStatusTransition(task.getId(), updateTaskStatusRequest.getStatus());
        }

        TaskStatus previousStatus = task.getTaskStatus();
        task.setTaskStatus(updateTaskStatusRequest.getStatus());

        taskRepository.save(task);

        if (eventPublisher != null && previousStatus != task.getTaskStatus()) {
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
                    task.getTaskStatus()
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
            com.Santhosh1802.ProjectManagement.dto.request.task.TaskSearchRequest request,
            Authentication authentication
    ) {
        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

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

            // Assignee filter
            if (Boolean.TRUE.equals(request.getUnassigned())) {
                predicates.add(cb.isNull(root.get("assignedTo")));
            } else if (request.getAssignedToId() != null) {
                predicates.add(cb.equal(root.get("assignedTo").get("id"), request.getAssignedToId()));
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
                        com.Santhosh1802.ProjectManagement.util.TaskStatus.DONE,
                        com.Santhosh1802.ProjectManagement.util.TaskStatus.CANCELLED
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