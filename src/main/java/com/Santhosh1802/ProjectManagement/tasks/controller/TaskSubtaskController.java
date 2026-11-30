package com.Santhosh1802.ProjectManagement.tasks.controller;

import com.Santhosh1802.ProjectManagement.tasks.dto.request.CreateSubtaskRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.ReorderSubtasksRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.UpdateSubtaskRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.SubtaskResponse;
import com.Santhosh1802.ProjectManagement.tasks.service.TaskSubtaskService;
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
@RequestMapping("/api/tasks/{taskId}/subtasks")
@Validated
public class TaskSubtaskController {

    private final TaskSubtaskService subtaskService;

    public TaskSubtaskController(TaskSubtaskService subtaskService) {
        this.subtaskService = subtaskService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    public ResponseEntity<ApiResponse<List<SubtaskResponse>>> listSubtasks(
            @PathVariable UUID taskId
    ) {
        List<SubtaskResponse> subtasks = subtaskService.listSubtasks(taskId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Subtasks retrieved successfully",
                subtasks
        ));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canUpdateStatus(#taskId, authentication)")
    public ResponseEntity<ApiResponse<SubtaskResponse>> createSubtask(
            @PathVariable UUID taskId,
            @Valid @RequestBody CreateSubtaskRequest request,
            Authentication authentication
    ) {
        SubtaskResponse created = subtaskService.createSubtask(taskId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Subtask created successfully",
                created
        ));
    }

    @PatchMapping("/{subtaskId}")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canUpdateStatus(#taskId, authentication)")
    public ResponseEntity<ApiResponse<SubtaskResponse>> updateSubtask(
            @PathVariable UUID taskId,
            @PathVariable UUID subtaskId,
            @Valid @RequestBody UpdateSubtaskRequest request,
            Authentication authentication
    ) {
        SubtaskResponse updated = subtaskService.updateSubtask(taskId, subtaskId, request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Subtask updated successfully",
                updated
        ));
    }

    @PutMapping("/reorder")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canUpdateStatus(#taskId, authentication)")
    public ResponseEntity<ApiResponse<List<SubtaskResponse>>> reorderSubtasks(
            @PathVariable UUID taskId,
            @Valid @RequestBody ReorderSubtasksRequest request,
            Authentication authentication
    ) {
        List<SubtaskResponse> reordered = subtaskService.reorderSubtasks(taskId, request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Subtasks reordered successfully",
                reordered
        ));
    }

    @DeleteMapping("/{subtaskId}")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canUpdateStatus(#taskId, authentication)")
    public ResponseEntity<ApiResponse<Boolean>> deleteSubtask(
            @PathVariable UUID taskId,
            @PathVariable UUID subtaskId
    ) {
        subtaskService.deleteSubtask(taskId, subtaskId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Subtask deleted successfully",
                true
        ));
    }
}
