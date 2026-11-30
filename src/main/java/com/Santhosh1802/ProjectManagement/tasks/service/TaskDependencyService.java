package com.Santhosh1802.ProjectManagement.tasks.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskDependencyValidationException;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.CreateTaskDependencyRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.ProjectDependencyEdgeDto;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.TaskDependenciesResponse;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.TaskDependencySummaryDto;
import com.Santhosh1802.ProjectManagement.tasks.entity.DependencyType;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskDependency;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskDependencyCreatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskDependencyRemovedEvent;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskDependencyRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class TaskDependencyService {

    private final TaskDependencyRepository taskDependencyRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    public TaskDependencyService(
            TaskDependencyRepository taskDependencyRepository,
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.taskDependencyRepository = taskDependencyRepository;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Creates a new dependency where 'task' depends on 'dependsOnTask' (prerequisite).
     */
    @Transactional
    public TaskDependencySummaryDto createDependency(
            CreateTaskDependencyRequest request,
            Authentication authentication
    ) {
        if (request.getTaskId().equals(request.getDependsOnTaskId())) {
            throw new TaskDependencyValidationException("A task cannot depend on itself (self-dependency is rejected).");
        }

        Task task = taskRepository.findById(request.getTaskId())
                .orElseThrow(() -> new TaskNotFoundException("Task of id: " + request.getTaskId() + " not found"));

        Task dependsOnTask = taskRepository.findById(request.getDependsOnTaskId())
                .orElseThrow(() -> new TaskNotFoundException("Prerequisite task of id: " + request.getDependsOnTaskId() + " not found"));

        if (!task.getProject().getId().equals(dependsOnTask.getProject().getId())) {
            throw new TaskDependencyValidationException("Both tasks must belong to the same project. Cross-project dependencies are not allowed.");
        }

        if (taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(task.getId(), dependsOnTask.getId())) {
            throw new TaskDependencyValidationException("Duplicate dependency: task '" + task.getTitle() + "' already depends on '" + dependsOnTask.getTitle() + "'.");
        }

        // Check for circular dependency
        // Adding edge dependsOnTask -> task: will there be a path from task to dependsOnTask?
        // In other words, if task is already an ancestor of dependsOnTask, adding this creates a cycle.
        detectCircularDependency(task.getId(), dependsOnTask.getId(), task.getProject().getId());

        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        TaskDependency dependency = TaskDependency.builder()
                .task(task)
                .dependsOnTask(dependsOnTask)
                .project(task.getProject())
                .dependencyType(request.getDependencyType())
                .createdBy(currentUser)
                .build();

        TaskDependency saved = taskDependencyRepository.save(dependency);

        if (eventPublisher != null) {
            eventPublisher.publishEvent(TaskDependencyCreatedEvent.of(
                    saved.getId(),
                    task.getProject().getId(),
                    task.getId(),
                    task.getTitle(),
                    dependsOnTask.getId(),
                    dependsOnTask.getTitle(),
                    saved.getDependencyType(),
                    currentUser.getId()
            ));
        }

        return toSummaryDto(saved, false);
    }

    /**
     * Removes a dependency by its ID.
     */
    @Transactional
    public void removeDependency(UUID dependencyId, Authentication authentication) {
        TaskDependency dependency = taskDependencyRepository.findById(dependencyId)
                .orElseThrow(() -> new TaskDependencyValidationException("Task dependency of id: " + dependencyId + " not found"));

        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        taskDependencyRepository.delete(dependency);

        if (eventPublisher != null) {
            eventPublisher.publishEvent(TaskDependencyRemovedEvent.of(
                    dependency.getId(),
                    dependency.getProject().getId(),
                    dependency.getTask().getId(),
                    dependency.getTask().getTitle(),
                    dependency.getDependsOnTask().getId(),
                    dependency.getDependsOnTask().getTitle(),
                    dependency.getDependencyType(),
                    currentUser.getId()
            ));
        }
    }

    /**
     * Retrieves all dependencies for a task:
     * - blockedBy: tasks that this task depends on (prerequisites)
     * - blocking: tasks that depend on this task (dependents)
     */
    @Transactional(readOnly = true)
    public TaskDependenciesResponse getTaskDependencies(UUID taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task of id: " + taskId + " not found"));

        List<TaskDependency> blockedByDeps = taskDependencyRepository.findByTaskId(taskId);
        List<TaskDependency> blockingDeps = taskDependencyRepository.findByDependsOnTaskId(taskId);

        List<TaskDependencySummaryDto> blockedByList = blockedByDeps.stream()
                .map(dep -> toSummaryDto(dep, false))
                .toList();

        List<TaskDependencySummaryDto> blockingList = blockingDeps.stream()
                .map(dep -> toSummaryDto(dep, true))
                .toList();

        // Task is blocked if any of its finish-to-start or blocked-by prerequisites is not DONE
        boolean isBlocked = blockedByDeps.stream()
                .anyMatch(dep -> dep.getDependsOnTask().getTaskStatus() != TaskStatus.DONE);

        return TaskDependenciesResponse.builder()
                .taskId(task.getId())
                .isBlocked(isBlocked)
                .blockedBy(blockedByList)
                .blocking(blockingList)
                .build();
    }

    /**
     * Retrieves all dependency edges across an entire project.
     */
    @Transactional(readOnly = true)
    public List<ProjectDependencyEdgeDto> getProjectDependencies(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException("Project of id: " + projectId + " not found");
        }

        return taskDependencyRepository.findByProjectId(projectId).stream()
                .map(dep -> ProjectDependencyEdgeDto.builder()
                        .dependencyId(dep.getId())
                        .sourceTaskId(dep.getDependsOnTask().getId())
                        .sourceTaskTitle(dep.getDependsOnTask().getTitle())
                        .targetTaskId(dep.getTask().getId())
                        .targetTaskTitle(dep.getTask().getTitle())
                        .dependencyType(dep.getDependencyType())
                        .createdAt(dep.getCreatedAt())
                        .build()
                )
                .toList();
    }

    /**
     * Validates whether a task can be transitioned to IN_PROGRESS or DONE based on dependency constraints.
     */
    @Transactional(readOnly = true)
    public void validateTaskStatusTransition(UUID taskId, TaskStatus newStatus) {
        if (newStatus == TaskStatus.IN_PROGRESS || newStatus == TaskStatus.DONE) {
            List<TaskDependency> prerequisites = taskDependencyRepository.findByTaskId(taskId);
            for (TaskDependency dep : prerequisites) {
                Task prerequisite = dep.getDependsOnTask();
                if (prerequisite.getTaskStatus() != TaskStatus.DONE) {
                    throw new TaskDependencyValidationException(
                            "Cannot transition task to " + newStatus + ". It is blocked by incomplete prerequisite task: '"
                                    + prerequisite.getTitle() + "' (status: " + prerequisite.getTaskStatus() + ")."
                    );
                }
            }
        }
    }

    /**
     * Checks if task is blocked by incomplete prerequisites.
     */
    @Transactional(readOnly = true)
    public boolean isTaskBlocked(UUID taskId) {
        List<TaskDependency> prerequisites = taskDependencyRepository.findByTaskId(taskId);
        return prerequisites.stream()
                .anyMatch(dep -> dep.getDependsOnTask().getTaskStatus() != TaskStatus.DONE);
    }

    /**
     * BFS / DFS cycle detection in the project's dependency graph.
     * We want to add an edge: dependsOnTaskId -> taskId (taskId depends on dependsOnTaskId).
     * If there is already a directed path from taskId to dependsOnTaskId, adding this creates a cycle.
     */
    private void detectCircularDependency(UUID taskId, UUID dependsOnTaskId, UUID projectId) {
        List<TaskDependency> existingDeps = taskDependencyRepository.findByProjectId(projectId);

        // Build adjacency list: node -> list of dependent tasks
        Map<UUID, List<UUID>> graph = new HashMap<>();
        for (TaskDependency dep : existingDeps) {
            graph.computeIfAbsent(dep.getDependsOnTask().getId(), k -> new ArrayList<>())
                    .add(dep.getTask().getId());
        }

        // Check if there is a path from taskId to dependsOnTaskId
        Set<UUID> visited = new HashSet<>();
        Queue<UUID> queue = new LinkedList<>();
        queue.add(taskId);
        visited.add(taskId);

        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            if (current.equals(dependsOnTaskId)) {
                throw new TaskDependencyValidationException(
                        "Circular dependency detected: adding this dependency creates a closed cycle in project task dependencies."
                );
            }

            List<UUID> neighbors = graph.getOrDefault(current, Collections.emptyList());
            for (UUID neighbor : neighbors) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    queue.add(neighbor);
                }
            }
        }
    }

    private TaskDependencySummaryDto toSummaryDto(TaskDependency dep, boolean isBlockingView) {
        Task targetTask = isBlockingView ? dep.getTask() : dep.getDependsOnTask();
        String createdByName = dep.getCreatedBy() != null
                ? (dep.getCreatedBy().getFirstName() + (dep.getCreatedBy().getLastName() != null ? " " + dep.getCreatedBy().getLastName() : "")).trim()
                : "Unknown";

        return TaskDependencySummaryDto.builder()
                .dependencyId(dep.getId())
                .taskId(targetTask.getId())
                .taskTitle(targetTask.getTitle())
                .taskStatus(targetTask.getTaskStatus())
                .taskPriority(targetTask.getTaskPriority())
                .dueDate(targetTask.getDueDate())
                .dependencyType(dep.getDependencyType())
                .createdById(dep.getCreatedBy() != null ? dep.getCreatedBy().getId() : null)
                .createdByName(createdByName)
                .createdAt(dep.getCreatedAt())
                .build();
    }
}
