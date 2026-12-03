package com.Santhosh1802.ProjectManagement.vibecoding.controller;

import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.vibecoding.dto.VibeCodingDtos.*;
import com.Santhosh1802.ProjectManagement.vibecoding.service.VibeCodingService;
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
public class VibeCodingController {

    private final VibeCodingService vibeCodingService;

    public VibeCodingController(VibeCodingService vibeCodingService) {
        this.vibeCodingService = vibeCodingService;
    }

    @GetMapping("/projects/{projectId}/ai/config")
    @PreAuthorize("@vibeCodingAuthorization.canViewProjectAi(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectAiConfigResponse>> getProjectConfig(
            @PathVariable UUID projectId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project AI configuration retrieved",
                vibeCodingService.getOrDefaultProjectConfig(projectId)
        ));
    }

    @PutMapping("/projects/{projectId}/ai/config")
    @PreAuthorize("@vibeCodingAuthorization.canManageProjectAi(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectAiConfigResponse>> updateProjectConfig(
            @PathVariable UUID projectId,
            @Valid @RequestBody UpdateProjectAiConfigRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project AI configuration updated",
                vibeCodingService.updateProjectConfig(projectId, request, authentication)
        ));
    }

    @GetMapping("/projects/{projectId}/ai/analytics")
    @PreAuthorize("@vibeCodingAuthorization.canViewProjectAi(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectAiAnalyticsResponse>> getProjectAnalytics(
            @PathVariable UUID projectId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project AI analytics retrieved",
                vibeCodingService.getProjectAnalytics(projectId)
        ));
    }

    @GetMapping("/tasks/{taskId}/ai/spec")
    @PreAuthorize("@vibeCodingAuthorization.canAccessTaskAi(#taskId, authentication)")
    public ResponseEntity<ApiResponse<TaskAiSpecResponse>> getTaskSpec(
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task AI specification retrieved",
                vibeCodingService.getOrDefaultTaskSpec(taskId)
        ));
    }

    @PutMapping("/tasks/{taskId}/ai/spec")
    @PreAuthorize("@vibeCodingAuthorization.canAccessTaskAi(#taskId, authentication)")
    public ResponseEntity<ApiResponse<TaskAiSpecResponse>> updateTaskSpec(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskAiSpecRequest request
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task AI specification updated",
                vibeCodingService.updateTaskSpec(taskId, request)
        ));
    }

    @PatchMapping("/tasks/{taskId}/ai/review-gate")
    @PreAuthorize("@vibeCodingAuthorization.canAccessTaskAi(#taskId, authentication)")
    public ResponseEntity<ApiResponse<TaskAiSpecResponse>> updateReviewGate(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateReviewGateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "AI review gate updated",
                vibeCodingService.updateReviewGate(taskId, request, authentication)
        ));
    }

    @GetMapping("/tasks/{taskId}/ai/prompt-bundle")
    @PreAuthorize("@vibeCodingAuthorization.canAccessTaskAi(#taskId, authentication)")
    public ResponseEntity<ApiResponse<GeneratedAgentPromptBundleResponse>> getPromptBundle(
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Agent prompt bundle generated",
                vibeCodingService.generatePromptBundle(taskId)
        ));
    }

    @GetMapping("/tasks/{taskId}/ai/runs")
    @PreAuthorize("@vibeCodingAuthorization.canAccessTaskAi(#taskId, authentication)")
    public ResponseEntity<ApiResponse<List<AiAgentRunResponse>>> listTaskRuns(
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "AI agent runs retrieved",
                vibeCodingService.listTaskRuns(taskId)
        ));
    }

    @PostMapping("/tasks/{taskId}/ai/runs")
    @PreAuthorize("@vibeCodingAuthorization.canAccessTaskAi(#taskId, authentication)")
    public ResponseEntity<ApiResponse<AiAgentRunResponse>> logAgentRun(
            @PathVariable UUID taskId,
            @Valid @RequestBody CreateAiAgentRunRequest request,
            Authentication authentication
    ) {
        AiAgentRunResponse created = vibeCodingService.logAgentRun(taskId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "AI agent run logged",
                created
        ));
    }

    @DeleteMapping("/tasks/{taskId}/ai/runs/{runId}")
    @PreAuthorize("@vibeCodingAuthorization.canAccessTaskAi(#taskId, authentication)")
    public ResponseEntity<ApiResponse<Void>> deleteAgentRun(
            @PathVariable UUID taskId,
            @PathVariable UUID runId
    ) {
        vibeCodingService.deleteAgentRun(taskId, runId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "AI agent run deleted",
                null
        ));
    }
}
