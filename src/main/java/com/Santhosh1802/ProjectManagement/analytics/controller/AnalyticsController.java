package com.Santhosh1802.ProjectManagement.analytics.controller;

import com.Santhosh1802.ProjectManagement.analytics.dto.response.BurndownPointDto;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.HistoricalAnalyticsResponse;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.OverviewAnalyticsResponse;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.ProjectAnalyticsResponse;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.WorkloadAnalyticsResponse;
import com.Santhosh1802.ProjectManagement.analytics.service.AnalyticsService;
import com.Santhosh1802.ProjectManagement.analytics.service.HistoricalAnalyticsService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
@Validated
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final HistoricalAnalyticsService historicalAnalyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this(analyticsService, null);
    }

    @Autowired
    public AnalyticsController(
            AnalyticsService analyticsService,
            @Autowired(required = false) HistoricalAnalyticsService historicalAnalyticsService
    ) {
        this.analyticsService = analyticsService;
        this.historicalAnalyticsService = historicalAnalyticsService;
    }

    /**
     * Overview metrics across all accessible projects.
     * GET /api/analytics/overview
     */
    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<OverviewAnalyticsResponse>> getOverview(
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        OverviewAnalyticsResponse overview = analyticsService.getOverviewAnalytics(authentication, workspaceId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Overview analytics retrieved successfully",
                overview
        ));
    }

    /**
     * Project specific metrics.
     * GET /api/analytics/projects/{projectId}
     */
    @GetMapping("/projects/{projectId}")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.canView(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectAnalyticsResponse>> getProjectAnalytics(
            @PathVariable UUID projectId,
            Authentication authentication
    ) {
        ProjectAnalyticsResponse projectAnalytics = analyticsService.getProjectAnalytics(projectId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project analytics retrieved successfully",
                projectAnalytics
        ));
    }

    /**
     * Team workload summary.
     * GET /api/analytics/workload?projectId=...
     */
    @GetMapping("/workload")
    public ResponseEntity<ApiResponse<WorkloadAnalyticsResponse>> getWorkload(
            @RequestParam(required = false) UUID projectId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        WorkloadAnalyticsResponse workload = analyticsService.getWorkloadAnalytics(projectId, authentication, workspaceId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workload analytics retrieved successfully",
                workload
        ));
    }

    /**
     * Historical analytics: Burndown/Burnup, Weekly Velocity, Cycle Time, Bottlenecks, and Time/Budget Utilization.
     * GET /api/analytics/historical?projectId=...&days=30
     */
    @GetMapping("/historical")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<HistoricalAnalyticsResponse>> getHistoricalAnalytics(
            @RequestParam(required = false) UUID projectId,
            @RequestParam(defaultValue = "30") int days,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        HistoricalAnalyticsResponse response = historicalAnalyticsService.getHistoricalAnalytics(
                projectId,
                days,
                authentication,
                workspaceId
        );
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Historical analytics retrieved successfully",
                response
        ));
    }

    /**
     * Capture or refresh today's daily metric snapshot for a project.
     * POST /api/analytics/projects/{projectId}/snapshots
     */
    @PostMapping("/projects/{projectId}/snapshots")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<BurndownPointDto>> captureProjectSnapshot(
            @PathVariable UUID projectId
    ) {
        BurndownPointDto snapshot = historicalAnalyticsService.captureDailySnapshot(projectId);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Project metric snapshot captured successfully",
                snapshot
        ));
    }
}
