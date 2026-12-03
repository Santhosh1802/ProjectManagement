package com.Santhosh1802.ProjectManagement.timetracking.controller;

import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.CreateProjectExpenseRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.ProjectBudgetSummaryResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.ProjectExpenseResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.UpdateMemberCapacityRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.UpdateProjectBudgetRequest;
import com.Santhosh1802.ProjectManagement.timetracking.service.ProjectBudgetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/budget")
@Validated
public class ProjectBudgetController {

    private final ProjectBudgetService projectBudgetService;

    public ProjectBudgetController(ProjectBudgetService projectBudgetService) {
        this.projectBudgetService = projectBudgetService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.canView(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectBudgetSummaryResponse>> getProjectBudgetSummary(
            @PathVariable UUID projectId
    ) {
        ProjectBudgetSummaryResponse summary = projectBudgetService.getProjectBudgetSummary(projectId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project budget summary retrieved successfully",
                summary
        ));
    }

    @PatchMapping("/settings")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectBudgetSummaryResponse>> updateBudgetSettings(
            @PathVariable UUID projectId,
            @Valid @RequestBody UpdateProjectBudgetRequest request,
            Authentication authentication
    ) {
        ProjectBudgetSummaryResponse updated = projectBudgetService.updateBudgetSettings(
                projectId,
                request,
                authentication
        );
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project budget settings updated successfully",
                updated
        ));
    }

    @PatchMapping("/members/{userId}/capacity")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectBudgetSummaryResponse>> updateMemberCapacity(
            @PathVariable UUID projectId,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateMemberCapacityRequest request
    ) {
        ProjectBudgetSummaryResponse updated = projectBudgetService.updateMemberCapacity(
                projectId,
                userId,
                request
        );
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Member capacity updated successfully",
                updated
        ));
    }

    @PostMapping("/expenses")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectExpenseResponse>> createExpense(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateProjectExpenseRequest request,
            Authentication authentication
    ) {
        ProjectExpenseResponse created = projectBudgetService.createExpense(projectId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Project expense added successfully",
                created
        ));
    }

    @DeleteMapping("/expenses/{expenseId}")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<Boolean>> deleteExpense(
            @PathVariable UUID projectId,
            @PathVariable UUID expenseId
    ) {
        boolean deleted = projectBudgetService.deleteExpense(projectId, expenseId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project expense deleted successfully",
                deleted
        ));
    }
}
