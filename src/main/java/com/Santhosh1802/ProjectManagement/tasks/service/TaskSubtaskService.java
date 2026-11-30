package com.Santhosh1802.ProjectManagement.tasks.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.tasks.exception.InvalidTaskAssignmentException;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.CreateSubtaskRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.ReorderSubtasksRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.UpdateSubtaskRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.SubtaskAssigneeDto;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.SubtaskResponse;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskSubtask;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskSubtaskToggledEvent;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskSubtaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class TaskSubtaskService {

    private final TaskSubtaskRepository subtaskRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ApplicationEventPublisher eventPublisher;

    public TaskSubtaskService(
            TaskSubtaskRepository subtaskRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectMemberRepository projectMemberRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher
    ) {
        this.subtaskRepository = subtaskRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<SubtaskResponse> listSubtasks(UUID taskId) {
        if (!taskRepository.existsById(taskId)) {
            throw new TaskNotFoundException("Task of id : " + taskId + " not found");
        }
        return subtaskRepository.findByTaskIdOrderBySortOrderAscCreatedAtAsc(taskId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SubtaskResponse createSubtask(
            UUID taskId,
            CreateSubtaskRequest request,
            Authentication authentication
    ) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task of id : " + taskId + " not found"));

        User creator = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        User assignee = resolveSubtaskAssignee(task.getProject(), request.getAssignedToId());
        validateSubtaskDueDate(task.getProject(), request.getDueDate());

        int nextSortOrder = subtaskRepository.findMaxSortOrderByTaskId(taskId) + 1;

        TaskSubtask subtask = TaskSubtask.builder()
                .task(task)
                .title(request.getTitle().trim())
                .completed(false)
                .sortOrder(nextSortOrder)
                .assignedTo(assignee)
                .dueDate(request.getDueDate())
                .createdBy(creator)
                .build();

        TaskSubtask saved = subtaskRepository.save(subtask);
        return toResponse(saved);
    }

    @Transactional
    public SubtaskResponse updateSubtask(
            UUID taskId,
            UUID subtaskId,
            UpdateSubtaskRequest request,
            Authentication authentication
    ) {
        TaskSubtask subtask = subtaskRepository.findById(subtaskId)
                .orElseThrow(() -> new IllegalArgumentException("Subtask not found with id: " + subtaskId));

        if (!subtask.getTask().getId().equals(taskId)) {
            throw new IllegalArgumentException("Subtask does not belong to task: " + taskId);
        }

        Task task = subtask.getTask();
        Project project = task.getProject();

        if (request.getTitle() != null) {
            String trimmed = request.getTitle().trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("Subtask title cannot be blank");
            }
            subtask.setTitle(trimmed);
        }

        if (Boolean.TRUE.equals(request.getClearAssignee())) {
            subtask.setAssignedTo(null);
        } else if (request.getAssignedToId() != null) {
            subtask.setAssignedTo(resolveSubtaskAssignee(project, request.getAssignedToId()));
        }

        if (Boolean.TRUE.equals(request.getClearDueDate())) {
            subtask.setDueDate(null);
        } else if (request.getDueDate() != null) {
            validateSubtaskDueDate(project, request.getDueDate());
            subtask.setDueDate(request.getDueDate());
        }

        if (request.getSortOrder() != null) {
            subtask.setSortOrder(request.getSortOrder());
        }

        boolean toggled = false;
        if (request.getCompleted() != null && request.getCompleted() != subtask.isCompleted()) {
            boolean nextCompleted = request.getCompleted();
            subtask.setCompleted(nextCompleted);
            subtask.setCompletedAt(nextCompleted ? Instant.now() : null);
            toggled = true;
        }

        TaskSubtask saved = subtaskRepository.save(subtask);

        if (toggled && eventPublisher != null) {
            UUID actorId = userRepository.findByEmail(authentication.getName())
                    .map(User::getId)
                    .orElse(null);

            eventPublisher.publishEvent(TaskSubtaskToggledEvent.of(
                    saved.getId(),
                    task.getId(),
                    project != null ? project.getId() : null,
                    actorId,
                    saved.getTitle(),
                    saved.isCompleted()
            ));
        }

        return toResponse(saved);
    }

    @Transactional
    public List<SubtaskResponse> reorderSubtasks(
            UUID taskId,
            ReorderSubtasksRequest request,
            Authentication authentication
    ) {
        if (!taskRepository.existsById(taskId)) {
            throw new TaskNotFoundException("Task of id : " + taskId + " not found");
        }

        List<TaskSubtask> existing = subtaskRepository.findByTaskIdOrderBySortOrderAscCreatedAtAsc(taskId);
        Map<UUID, TaskSubtask> byId = new LinkedHashMap<>();
        for (TaskSubtask s : existing) {
            byId.put(s.getId(), s);
        }

        int order = 0;
        Set<UUID> handled = new HashSet<>();
        for (UUID id : request.getSubtaskIds()) {
            TaskSubtask s = byId.get(id);
            if (s != null && handled.add(id)) {
                s.setSortOrder(order++);
            }
        }
        for (TaskSubtask s : existing) {
            if (handled.add(s.getId())) {
                s.setSortOrder(order++);
            }
        }

        subtaskRepository.saveAll(existing);
        return existing.stream()
                .sorted(Comparator.comparingInt(TaskSubtask::getSortOrder))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void deleteSubtask(UUID taskId, UUID subtaskId) {
        TaskSubtask subtask = subtaskRepository.findById(subtaskId)
                .orElseThrow(() -> new IllegalArgumentException("Subtask not found with id: " + subtaskId));

        if (!subtask.getTask().getId().equals(taskId)) {
            throw new IllegalArgumentException("Subtask does not belong to task: " + taskId);
        }

        subtaskRepository.delete(subtask);
    }

    private User resolveSubtaskAssignee(Project project, UUID assignedToId) {
        if (assignedToId == null) {
            return null;
        }
        User assignee = userRepository.findById(assignedToId)
                .orElseThrow(() -> new UserNotFoundException("User of id : " + assignedToId + " not found"));

        if (Boolean.FALSE.equals(assignee.getIsActive())) {
            throw new InvalidTaskAssignmentException(
                    "Cannot assign subtask to an inactive user (id: " + assignee.getId() + ")"
            );
        }

        boolean isOwner = project.getOwner() != null && project.getOwner().getId().equals(assignee.getId());
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), assignee.getId());
        if (!isOwner && !isMember) {
            throw new InvalidTaskAssignmentException(
                    "Assigned user of id: " + assignee.getId() + " does not belong to project " + project.getId()
            );
        }

        return assignee;
    }

    private void validateSubtaskDueDate(Project project, Instant dueDate) {
        if (dueDate == null || project == null) {
            return;
        }
        if (project.getStartDate() != null && dueDate.isBefore(project.getStartDate())) {
            throw new IllegalArgumentException(
                    "Subtask due date cannot be before project start date (" + project.getStartDate() + ")"
            );
        }
        if (project.getDueDate() != null && dueDate.isAfter(project.getDueDate())) {
            throw new IllegalArgumentException(
                    "Subtask due date cannot be after project due date (" + project.getDueDate() + ")"
            );
        }
    }

    private SubtaskResponse toResponse(TaskSubtask s) {
        User assignee = s.getAssignedTo();
        SubtaskAssigneeDto assigneeDto = assignee != null
                ? new SubtaskAssigneeDto(
                        assignee.getId(),
                        assignee.getFirstName(),
                        assignee.getLastName(),
                        assignee.getEmail()
                )
                : null;

        return new SubtaskResponse(
                s.getId(),
                s.getTask().getId(),
                s.getTitle(),
                s.isCompleted(),
                s.getSortOrder(),
                assigneeDto,
                s.getDueDate(),
                s.getCompletedAt(),
                s.getCreatedBy() != null ? s.getCreatedBy().getId() : null,
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }
}
