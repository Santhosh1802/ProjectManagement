package com.Santhosh1802.ProjectManagement.workflow.controller;

import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.workflow.dto.CreateWorkflowRuleRequest;
import com.Santhosh1802.ProjectManagement.workflow.dto.UpdateWorkflowRuleRequest;
import com.Santhosh1802.ProjectManagement.workflow.dto.WorkflowExecutionLogResponse;
import com.Santhosh1802.ProjectManagement.workflow.dto.WorkflowRuleResponse;
import com.Santhosh1802.ProjectManagement.workflow.service.WorkflowRuleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class WorkflowRuleController {

    private final WorkflowRuleService workflowRuleService;

    public WorkflowRuleController(WorkflowRuleService workflowRuleService) {
        this.workflowRuleService = workflowRuleService;
    }

    @GetMapping("/projects/{projectId}/workflow-rules")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.canView(#projectId, authentication)")
    public ResponseEntity<ApiResponse<List<WorkflowRuleResponse>>> getRulesByProject(
            @PathVariable UUID projectId
    ) {
        List<WorkflowRuleResponse> rules = workflowRuleService.getRulesByProject(projectId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow rules retrieved",
                rules
        ));
    }

    @PostMapping("/projects/{projectId}/workflow-rules")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canManageProject(#projectId, authentication)")
    public ResponseEntity<ApiResponse<WorkflowRuleResponse>> createRule(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateWorkflowRuleRequest request,
            Authentication authentication
    ) {
        WorkflowRuleResponse created = workflowRuleService.createRule(projectId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Workflow rule created",
                created
        ));
    }

    @GetMapping("/workflow-rules/{ruleId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<WorkflowRuleResponse>> getRuleById(
            @PathVariable UUID ruleId
    ) {
        WorkflowRuleResponse rule = workflowRuleService.getRuleById(ruleId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow rule retrieved",
                rule
        ));
    }

    @PutMapping("/workflow-rules/{ruleId}")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canManageProject(@workflowRuleService.getRuleById(#ruleId).projectId, authentication)")
    public ResponseEntity<ApiResponse<WorkflowRuleResponse>> updateRule(
            @PathVariable UUID ruleId,
            @Valid @RequestBody UpdateWorkflowRuleRequest request,
            Authentication authentication
    ) {
        WorkflowRuleResponse updated = workflowRuleService.updateRule(ruleId, request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow rule updated",
                updated
        ));
    }

    @PatchMapping("/workflow-rules/{ruleId}/toggle")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canManageProject(@workflowRuleService.getRuleById(#ruleId).projectId, authentication)")
    public ResponseEntity<ApiResponse<WorkflowRuleResponse>> toggleRule(
            @PathVariable UUID ruleId
    ) {
        WorkflowRuleResponse toggled = workflowRuleService.toggleRule(ruleId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow rule toggled",
                toggled
        ));
    }

    @DeleteMapping("/workflow-rules/{ruleId}")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canManageProject(@workflowRuleService.getRuleById(#ruleId).projectId, authentication)")
    public ResponseEntity<ApiResponse<Void>> deleteRule(
            @PathVariable UUID ruleId
    ) {
        workflowRuleService.deleteRule(ruleId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow rule deleted",
                null
        ));
    }

    @GetMapping("/workflow-rules/{ruleId}/executions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<WorkflowExecutionLogResponse>>> getRuleExecutions(
            @PathVariable UUID ruleId
    ) {
        List<WorkflowExecutionLogResponse> executions = workflowRuleService.getRecentExecutions(ruleId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workflow execution logs retrieved",
                executions
        ));
    }
}
