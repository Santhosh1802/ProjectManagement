package com.Santhosh1802.ProjectManagement.workflow.column.controller;

import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.ApplyWorkflowTemplateRequest;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.CreateWorkflowColumnRequest;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.ReorderWorkflowColumnsRequest;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.UpdateWorkflowColumnRequest;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.WorkflowColumnResponse;
import com.Santhosh1802.ProjectManagement.workflow.column.service.ProjectWorkflowColumnService;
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
@RequestMapping("/api/projects/{projectId}/workflow-columns")
@Validated
public class ProjectWorkflowColumnController {

    private final ProjectWorkflowColumnService workflowColumnService;

    public ProjectWorkflowColumnController(ProjectWorkflowColumnService workflowColumnService) {
        this.workflowColumnService = workflowColumnService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.canView(#projectId, authentication)")
    public ResponseEntity<ApiResponse<List<WorkflowColumnResponse>>> listColumns(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "false") boolean includeArchived
    ) {
        List<WorkflowColumnResponse> columns = workflowColumnService.listColumns(projectId, includeArchived);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow columns retrieved successfully",
                columns
        ));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<WorkflowColumnResponse>> createColumn(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateWorkflowColumnRequest request,
            Authentication authentication
    ) {
        WorkflowColumnResponse created = workflowColumnService.createColumn(projectId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Workflow column created successfully",
                created
        ));
    }

    @PatchMapping("/{columnId}")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<WorkflowColumnResponse>> updateColumn(
            @PathVariable UUID projectId,
            @PathVariable UUID columnId,
            @Valid @RequestBody UpdateWorkflowColumnRequest request
    ) {
        WorkflowColumnResponse updated = workflowColumnService.updateColumn(projectId, columnId, request);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow column updated successfully",
                updated
        ));
    }

    @PutMapping("/reorder")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<List<WorkflowColumnResponse>>> reorderColumns(
            @PathVariable UUID projectId,
            @Valid @RequestBody ReorderWorkflowColumnsRequest request
    ) {
        List<WorkflowColumnResponse> reordered = workflowColumnService.reorderColumns(projectId, request);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow columns reordered successfully",
                reordered
        ));
    }

    @PostMapping("/apply-template")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<List<WorkflowColumnResponse>>> applyTemplate(
            @PathVariable UUID projectId,
            @Valid @RequestBody ApplyWorkflowTemplateRequest request,
            Authentication authentication
    ) {
        List<WorkflowColumnResponse> columns = workflowColumnService.applyTemplate(projectId, request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow template applied successfully",
                columns
        ));
    }

    @DeleteMapping("/{columnId}")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<Boolean>> deleteColumn(
            @PathVariable UUID projectId,
            @PathVariable UUID columnId,
            @RequestParam(required = false) UUID fallbackColumnId
    ) {
        workflowColumnService.deleteColumn(projectId, columnId, fallbackColumnId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow column deleted successfully",
                true
        ));
    }
}
