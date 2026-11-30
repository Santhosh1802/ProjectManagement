package com.Santhosh1802.ProjectManagement.tasks.controller;

import com.Santhosh1802.ProjectManagement.tasks.dto.request.CreateTaskDependencyRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.ProjectDependencyEdgeDto;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.TaskDependenciesResponse;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.TaskDependencySummaryDto;
import com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/task-dependencies")
@Validated
public class TaskDependencyController {

    private final TaskDependencyService taskDependencyService;

    public TaskDependencyController(TaskDependencyService taskDependencyService) {
        this.taskDependencyService = taskDependencyService;
    }

    /**
     * Create a task dependency (task depends on dependsOnTask).
     * POST /api/task-dependencies
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canManageTask(#request.taskId, authentication)")
    public ResponseEntity<ApiResponse<TaskDependencySummaryDto>> createDependency(
            @Valid @RequestBody CreateTaskDependencyRequest request,
            Authentication authentication
    ) {
        TaskDependencySummaryDto summary = taskDependencyService.createDependency(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Task dependency created successfully",
                summary
        ));
    }

    /**
     * Delete a task dependency by ID.
     * DELETE /api/task-dependencies/{dependencyId}
     */
    @DeleteMapping("/{dependencyId}")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canManageTaskDependency(#dependencyId, authentication)")
    public ResponseEntity<ApiResponse<Boolean>> removeDependency(
            @PathVariable UUID dependencyId,
            Authentication authentication
    ) {
        taskDependencyService.removeDependency(dependencyId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task dependency removed successfully",
                true
        ));
    }

    /**
     * Get dependencies for a specific task (both blocked-by prerequisites and blocking dependents).
     * GET /api/task-dependencies/task/{taskId}
     */
    @GetMapping("/task/{taskId}")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    public ResponseEntity<ApiResponse<TaskDependenciesResponse>> getTaskDependencies(
            @PathVariable UUID taskId
    ) {
        TaskDependenciesResponse response = taskDependencyService.getTaskDependencies(taskId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task dependencies retrieved successfully",
                response
        ));
    }

    /**
     * Get all dependencies for an entire project.
     * GET /api/task-dependencies/project/{projectId}
     */
    @GetMapping("/project/{projectId}")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewProjectTasks(#projectId, authentication)")
    public ResponseEntity<ApiResponse<List<ProjectDependencyEdgeDto>>> getProjectDependencies(
            @PathVariable UUID projectId
    ) {
        List<ProjectDependencyEdgeDto> response = taskDependencyService.getProjectDependencies(projectId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project dependencies retrieved successfully",
                response
        ));
    }
}
