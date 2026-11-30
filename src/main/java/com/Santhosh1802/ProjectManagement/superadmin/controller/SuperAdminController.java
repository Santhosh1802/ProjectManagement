package com.Santhosh1802.ProjectManagement.superadmin.controller;

import com.Santhosh1802.ProjectManagement.audit.dto.response.ActivityLogResponse;
import com.Santhosh1802.ProjectManagement.platform.kafka.KafkaPipelineStatusService;
import com.Santhosh1802.ProjectManagement.superadmin.dto.PlatformOverviewResponse;
import com.Santhosh1802.ProjectManagement.superadmin.dto.SuperAdminUserResponse;
import com.Santhosh1802.ProjectManagement.superadmin.dto.SuperAdminWorkspaceResponse;
import com.Santhosh1802.ProjectManagement.superadmin.dto.UpdateUserActiveStatusRequest;
import com.Santhosh1802.ProjectManagement.superadmin.dto.UpdateUserRoleRequest;
import com.Santhosh1802.ProjectManagement.superadmin.dto.UpdateWorkspaceStatusRequest;
import com.Santhosh1802.ProjectManagement.superadmin.dto.UpdateWorkspacePlanRequest;
import com.Santhosh1802.ProjectManagement.superadmin.service.SuperAdminService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.platform.dto.PageResponse;
import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/super-admin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminController {

    private final SuperAdminService superAdminService;
    private final KafkaPipelineStatusService kafkaPipelineStatusService;
    private final com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService;

    public SuperAdminController(
            SuperAdminService superAdminService,
            KafkaPipelineStatusService kafkaPipelineStatusService,
            com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService
    ) {
        this.superAdminService = superAdminService;
        this.kafkaPipelineStatusService = kafkaPipelineStatusService;
        this.accessPolicyService = accessPolicyService;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<PlatformOverviewResponse>> getPlatformOverview() {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Platform overview retrieved successfully",
                superAdminService.getPlatformOverview()
        ));
    }

    @GetMapping("/kafka-status")
    public ResponseEntity<ApiResponse<KafkaPipelineStatusService.KafkaStatusSnapshot>> getKafkaStatus() {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Kafka pipeline status retrieved successfully",
                kafkaPipelineStatusService.getSnapshot()
        ));
    }

    @GetMapping("/workspaces")
    public ResponseEntity<ApiResponse<PageResponse<SuperAdminWorkspaceResponse>>> getAllWorkspaces(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) WorkspaceType type,
            @RequestParam(required = false) WorkspaceStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workspaces retrieved successfully",
                superAdminService.getAllWorkspaces(keyword, type, status, page, size)
        ));
    }

    @PatchMapping("/workspaces/{workspaceId}/status")
    public ResponseEntity<ApiResponse<SuperAdminWorkspaceResponse>> updateWorkspaceStatus(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody UpdateWorkspaceStatusRequest request
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workspace status updated successfully",
                superAdminService.updateWorkspaceStatus(workspaceId, request.status())
        ));
    }

    @PatchMapping("/workspaces/{workspaceId}/plan")
    public ResponseEntity<ApiResponse<SuperAdminWorkspaceResponse>> updateWorkspacePlan(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody UpdateWorkspacePlanRequest request
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workspace plan updated successfully",
                superAdminService.updateWorkspacePlan(workspaceId, request.planTier())
        ));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<SuperAdminUserResponse>>> getAllUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Users retrieved successfully",
                superAdminService.getAllUsers(keyword, role, isActive, page, size)
        ));
    }

    @PatchMapping("/users/{userId}/role")
    public ResponseEntity<ApiResponse<SuperAdminUserResponse>> updateUserRole(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRoleRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "User role updated successfully",
                superAdminService.updateUserRole(userId, request.role(), authentication)
        ));
    }

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<ApiResponse<SuperAdminUserResponse>> updateUserActiveStatus(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserActiveStatusRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "User active status updated successfully",
                superAdminService.updateUserActiveStatus(userId, request.isActive(), authentication)
        ));
    }

    @PatchMapping("/users/{userId}/verify-email")
    public ResponseEntity<ApiResponse<SuperAdminUserResponse>> verifyUserEmail(@PathVariable UUID userId) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "User email verified successfully",
                superAdminService.verifyUserEmail(userId)
        ));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<PageResponse<ActivityLogResponse>>> getPlatformAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Platform audit logs retrieved successfully",
                superAdminService.getPlatformAuditLogs(page, size)
        ));
    }

    @GetMapping("/access-policy")
    public ResponseEntity<ApiResponse<com.Santhosh1802.ProjectManagement.superadmin.dto.AccessControlPolicyDto>> getAccessPolicy() {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Access control policy retrieved successfully",
                accessPolicyService.getPolicy()
        ));
    }

    @PutMapping("/access-policy")
    public ResponseEntity<ApiResponse<com.Santhosh1802.ProjectManagement.superadmin.dto.AccessControlPolicyDto>> updateAccessPolicy(
            @RequestBody com.Santhosh1802.ProjectManagement.superadmin.dto.AccessControlPolicyDto request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Access control policy updated successfully",
                accessPolicyService.updatePolicy(request, authentication)
        ));
    }

    @PostMapping("/access-policy/reset")
    public ResponseEntity<ApiResponse<com.Santhosh1802.ProjectManagement.superadmin.dto.AccessControlPolicyDto>> resetAccessPolicy(
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Access control policy reset to defaults",
                accessPolicyService.resetToDefaults(authentication)
        ));
    }
}
