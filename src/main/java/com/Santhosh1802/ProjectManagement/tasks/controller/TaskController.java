package com.Santhosh1802.ProjectManagement.tasks.controller;

import com.Santhosh1802.ProjectManagement.tasks.dto.request.CreateTaskRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.GetTaskByIdRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.UpdateTaskDetailsRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.UpdateTaskScheduleRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.UpdateTaskStatusRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.GetTaskResponse;
import com.Santhosh1802.ProjectManagement.tasks.service.TaskService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.platform.dto.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
@Validated
public class TaskController {

    @Autowired
    private TaskService taskService;


    /**
     * Creates a new task.
     *
     * @param createTaskRequest task creation details
     * @return created task
     */
    @PostMapping("/create")
    public ResponseEntity<ApiResponse<GetTaskResponse>> createTask(
            @Valid @RequestBody CreateTaskRequest createTaskRequest,Authentication authentication
    ) {

        GetTaskResponse getTaskResponse =
                taskService.createTask(createTaskRequest,authentication);

        ApiResponse<GetTaskResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Task created successfully",
                getTaskResponse
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    /**
     * Retrieves a task by its ID.
     *
     * @param id task ID
     * @return task details
     */
    @GetMapping("/id")
    public ResponseEntity<ApiResponse<GetTaskResponse>> getTaskById(
            @RequestParam UUID id
    ) {

        GetTaskResponse getTaskResponse =
                taskService.getTaskById(
                        new GetTaskByIdRequest(id)
                );

        ApiResponse<GetTaskResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task found",
                getTaskResponse
        );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Retrieves all tasks using pagination.
     *
     * @param page zero-based page number
     * @param size number of tasks per page
     * @return paginated tasks
     */
    @GetMapping("/all")
    public ResponseEntity<ApiResponse<PageResponse<GetTaskResponse>>> getAllTasks(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page cannot be less than 0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot exceed 100") int size
    ) {

        PageResponse<GetTaskResponse> taskResponse =
                taskService.getAllTasks(page, size);

        ApiResponse<PageResponse<GetTaskResponse>> response =
                new ApiResponse<>(
                        LocalDateTime.now(),
                        HttpStatus.OK.value(),
                        "Tasks found",
                        taskResponse
                );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Advanced task search and filtering.
     *
     * @param request search parameters
     * @param authentication current authentication
     * @return paginated filtered tasks
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PageResponse<GetTaskResponse>>> searchTasks(
            @Valid @ModelAttribute com.Santhosh1802.ProjectManagement.tasks.dto.request.TaskSearchRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        PageResponse<GetTaskResponse> taskResponse =
                taskService.searchTasks(request, authentication, workspaceId);

        ApiResponse<PageResponse<GetTaskResponse>> response =
                new ApiResponse<>(
                        LocalDateTime.now(),
                        HttpStatus.OK.value(),
                        "Tasks fetched successfully",
                        taskResponse
                );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Retrieves all tasks belonging to a project using pagination.
     *
     * @param projectId project ID
     * @param page zero-based page number
     * @param size number of tasks per page
     * @return paginated project tasks
     */
    @GetMapping("/by-project")
    public ResponseEntity<ApiResponse<PageResponse<GetTaskResponse>>> getTasksByProject(
            @RequestParam UUID projectId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page cannot be less than 0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot exceed 100") int size,
            Authentication authentication
    ) {

        PageResponse<GetTaskResponse> taskResponse =
                taskService.getTasksByProject(
                        new GetTaskByIdRequest(projectId),
                        page,
                        size,
                        authentication
                );

        ApiResponse<PageResponse<GetTaskResponse>> response =
                new ApiResponse<>(
                        LocalDateTime.now(),
                        HttpStatus.OK.value(),
                        "Tasks found",
                        taskResponse
                );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Retrieves tasks assigned to a user using pagination.
     *
     * @param assignedToId assigned user ID
     * @param page zero-based page number
     * @param size number of tasks per page
     * @return paginated assigned tasks
     */
    @GetMapping("/assigned-to")
    public ResponseEntity<ApiResponse<PageResponse<GetTaskResponse>>> getTasksByAssignedToUser(
            @RequestParam UUID assignedToId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page cannot be less than 0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot exceed 100") int size
    ) {

        PageResponse<GetTaskResponse> taskResponse =
                taskService.getTasksAssignedToUser(
                        new GetTaskByIdRequest(assignedToId),
                        page,
                        size
                );

        ApiResponse<PageResponse<GetTaskResponse>> response =
                new ApiResponse<>(
                        LocalDateTime.now(),
                        HttpStatus.OK.value(),
                        "Tasks found",
                        taskResponse
                );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Retrieves tasks created by a user using pagination.
     *
     * @param createdByUserId creator user ID
     * @param page zero-based page number
     * @param size number of tasks per page
     * @return paginated created tasks
     */
    @GetMapping("/created-by")
    public ResponseEntity<ApiResponse<PageResponse<GetTaskResponse>>> getTasksCreatedByUser(
            @RequestParam UUID createdByUserId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page cannot be less than 0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot exceed 100") int size
    ) {

        PageResponse<GetTaskResponse> taskResponse =
                taskService.getTasksCreatedByUser(
                        new GetTaskByIdRequest(createdByUserId),
                        page,
                        size
                );

        ApiResponse<PageResponse<GetTaskResponse>> response =
                new ApiResponse<>(
                        LocalDateTime.now(),
                        HttpStatus.OK.value(),
                        "Tasks found",
                        taskResponse
                );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Updates all editable details of an existing task.
     *
     * @param updateTaskDetailsRequest updated task details
     * @return updated task
     */
    @PutMapping("/update-details")
    public ResponseEntity<ApiResponse<GetTaskResponse>> updateTaskDetails(
            @Valid @RequestBody UpdateTaskDetailsRequest updateTaskDetailsRequest
    ) {

        GetTaskResponse getTaskResponse =
                taskService.updateTaskDetails(updateTaskDetailsRequest);

        ApiResponse<GetTaskResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task updated successfully",
                getTaskResponse
        );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Partially updates a task's timeline schedule, milestone status, or phase assignment.
     *
     * @param taskId task ID
     * @param request schedule update fields
     * @return updated task
     */
    @PatchMapping("/{taskId}/schedule")
    public ResponseEntity<ApiResponse<GetTaskResponse>> updateTaskSchedule(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskScheduleRequest request
    ) {
        GetTaskResponse getTaskResponse = taskService.updateTaskSchedule(taskId, request);

        ApiResponse<GetTaskResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task schedule updated successfully",
                getTaskResponse
        );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Updates the status of an existing task.
     *
     * @param updateTaskStatusRequest task ID and new status
     * @return updated task
     */
    @PutMapping("/update-status")
    public ResponseEntity<ApiResponse<GetTaskResponse>> updateTaskStatus(
            @Valid @RequestBody UpdateTaskStatusRequest updateTaskStatusRequest
    ) {

        GetTaskResponse getTaskResponse =
                taskService.updateTaskStatus(updateTaskStatusRequest);

        ApiResponse<GetTaskResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task status updated successfully",
                getTaskResponse
        );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }


    /**
     * Deletes a task by its ID.
     *
     * @param id task ID
     * @return deletion result
     */
    @DeleteMapping("/delete")
    public ResponseEntity<ApiResponse<Boolean>> deleteTaskById(
            @RequestParam UUID id
    ) {

        Boolean deleteTaskResponse =
                taskService.deleteTask(
                        new GetTaskByIdRequest(id)
                );

        ApiResponse<Boolean> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task deleted successfully",
                deleteTaskResponse
        );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }
}