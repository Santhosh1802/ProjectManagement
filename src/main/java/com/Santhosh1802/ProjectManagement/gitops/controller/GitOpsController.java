package com.Santhosh1802.ProjectManagement.gitops.controller;

import com.Santhosh1802.ProjectManagement.gitops.dto.*;
import com.Santhosh1802.ProjectManagement.gitops.service.GitOpsService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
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
public class GitOpsController {

    private final GitOpsService gitOpsService;

    public GitOpsController(GitOpsService gitOpsService) {
        this.gitOpsService = gitOpsService;
    }

    @GetMapping("/projects/{projectId}/git/repositories")
    @PreAuthorize("@gitOpsAuthorization.canViewProjectGit(#projectId, authentication)")
    public ResponseEntity<ApiResponse<List<GitRepositoryResponse>>> listRepositories(
            @PathVariable UUID projectId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Git repositories retrieved successfully",
                gitOpsService.listProjectRepositories(projectId)
        ));
    }

    @PostMapping("/projects/{projectId}/git/repositories")
    @PreAuthorize("@gitOpsAuthorization.canManageProjectGit(#projectId, authentication)")
    public ResponseEntity<ApiResponse<GitRepositoryResponse>> connectRepository(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateGitRepositoryRequest request,
            Authentication authentication
    ) {
        GitRepositoryResponse created = gitOpsService.connectRepository(projectId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Git repository connected successfully",
                created
        ));
    }

    @PostMapping("/projects/{projectId}/git/repositories/{repositoryId}/rotate-secret")
    @PreAuthorize("@gitOpsAuthorization.canManageProjectGit(#projectId, authentication)")
    public ResponseEntity<ApiResponse<GitRepositoryResponse>> rotateSecret(
            @PathVariable UUID projectId,
            @PathVariable UUID repositoryId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Webhook secret rotated successfully",
                gitOpsService.rotateWebhookSecret(projectId, repositoryId)
        ));
    }

    @DeleteMapping("/projects/{projectId}/git/repositories/{repositoryId}")
    @PreAuthorize("@gitOpsAuthorization.canManageProjectGit(#projectId, authentication)")
    public ResponseEntity<ApiResponse<Void>> deleteRepository(
            @PathVariable UUID projectId,
            @PathVariable UUID repositoryId
    ) {
        gitOpsService.deleteRepository(projectId, repositoryId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Git repository disconnected",
                null
        ));
    }

    @GetMapping("/tasks/{taskId}/git/links")
    @PreAuthorize("@gitOpsAuthorization.canAccessTaskGit(#taskId, authentication)")
    public ResponseEntity<ApiResponse<List<TaskGitLinkResponse>>> listTaskGitLinks(
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task Git links retrieved successfully",
                gitOpsService.listTaskGitLinks(taskId)
        ));
    }

    @GetMapping("/tasks/{taskId}/git/branch-suggestion")
    @PreAuthorize("@gitOpsAuthorization.canAccessTaskGit(#taskId, authentication)")
    public ResponseEntity<ApiResponse<TaskBranchSuggestionResponse>> getBranchSuggestion(
            @PathVariable UUID taskId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Branch suggestion generated",
                gitOpsService.getBranchSuggestion(taskId)
        ));
    }

    @PostMapping("/tasks/{taskId}/git/links")
    @PreAuthorize("@gitOpsAuthorization.canAccessTaskGit(#taskId, authentication)")
    public ResponseEntity<ApiResponse<TaskGitLinkResponse>> addManualLink(
            @PathVariable UUID taskId,
            @Valid @RequestBody CreateManualGitLinkRequest request,
            Authentication authentication
    ) {
        TaskGitLinkResponse created = gitOpsService.addManualGitLink(taskId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Git link added to task",
                created
        ));
    }

    @DeleteMapping("/tasks/{taskId}/git/links/{linkId}")
    @PreAuthorize("@gitOpsAuthorization.canAccessTaskGit(#taskId, authentication)")
    public ResponseEntity<ApiResponse<Void>> deleteTaskLink(
            @PathVariable UUID taskId,
            @PathVariable UUID linkId
    ) {
        gitOpsService.deleteTaskGitLink(taskId, linkId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Git link removed",
                null
        ));
    }
}
