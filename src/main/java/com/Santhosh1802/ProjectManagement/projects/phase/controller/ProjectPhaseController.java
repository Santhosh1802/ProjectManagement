package com.Santhosh1802.ProjectManagement.projects.phase.controller;

import com.Santhosh1802.ProjectManagement.projects.phase.dto.request.CreatePhaseRequest;
import com.Santhosh1802.ProjectManagement.projects.phase.dto.request.ReorderPhasesRequest;
import com.Santhosh1802.ProjectManagement.projects.phase.dto.request.UpdatePhaseRequest;
import com.Santhosh1802.ProjectManagement.projects.phase.dto.response.ProjectPhaseResponse;
import com.Santhosh1802.ProjectManagement.projects.phase.service.ProjectPhaseService;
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
@RequestMapping("/api/projects/{projectId}/phases")
@Validated
public class ProjectPhaseController {

    private final ProjectPhaseService projectPhaseService;

    public ProjectPhaseController(ProjectPhaseService projectPhaseService) {
        this.projectPhaseService = projectPhaseService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.canView(#projectId, authentication)")
    public ResponseEntity<ApiResponse<List<ProjectPhaseResponse>>> listPhases(
            @PathVariable UUID projectId
    ) {
        List<ProjectPhaseResponse> phases = projectPhaseService.listPhases(projectId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project phases retrieved successfully",
                phases
        ));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectPhaseResponse>> createPhase(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreatePhaseRequest request,
            Authentication authentication
    ) {
        ProjectPhaseResponse created = projectPhaseService.createPhase(projectId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Project phase created successfully",
                created
        ));
    }

    @PatchMapping("/{phaseId}")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<ProjectPhaseResponse>> updatePhase(
            @PathVariable UUID projectId,
            @PathVariable UUID phaseId,
            @Valid @RequestBody UpdatePhaseRequest request
    ) {
        ProjectPhaseResponse updated = projectPhaseService.updatePhase(projectId, phaseId, request);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project phase updated successfully",
                updated
        ));
    }

    @PutMapping("/reorder")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<List<ProjectPhaseResponse>>> reorderPhases(
            @PathVariable UUID projectId,
            @Valid @RequestBody ReorderPhasesRequest request
    ) {
        List<ProjectPhaseResponse> reordered = projectPhaseService.reorderPhases(projectId, request);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project phases reordered successfully",
                reordered
        ));
    }

    @DeleteMapping("/{phaseId}")
    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    public ResponseEntity<ApiResponse<Boolean>> deletePhase(
            @PathVariable UUID projectId,
            @PathVariable UUID phaseId
    ) {
        projectPhaseService.deletePhase(projectId, phaseId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project phase deleted successfully",
                true
        ));
    }
}
