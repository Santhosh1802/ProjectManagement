package com.Santhosh1802.ProjectManagement.workspace.controller;

import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.workspace.dto.AcceptInvitationRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.CreateOrganizationRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.InviteMemberRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.TransferOwnershipRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.UpdateMemberRoleRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.UpdateWorkspaceRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.WorkspaceInvitationResponse;
import com.Santhosh1802.ProjectManagement.workspace.dto.WorkspaceMemberResponse;
import com.Santhosh1802.ProjectManagement.workspace.dto.WorkspaceResponse;
import com.Santhosh1802.ProjectManagement.workspace.service.WorkspaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    /**
     * Lists all workspaces accessible to the authenticated user.
     */
    @GetMapping("/api/workspaces")
    public ResponseEntity<ApiResponse<List<WorkspaceResponse>>> getWorkspaces(Authentication authentication) {
        List<WorkspaceResponse> workspaces = workspaceService.getAccessibleWorkspaces(authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workspaces retrieved successfully",
                workspaces
        ));
    }

    /**
     * Creates a new organization workspace.
     */
    @PostMapping("/api/organizations")
    public ResponseEntity<ApiResponse<WorkspaceResponse>> createOrganization(
            @Valid @RequestBody CreateOrganizationRequest request,
            Authentication authentication
    ) {
        WorkspaceResponse response = workspaceService.createOrganization(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Organization created successfully",
                response
        ));
    }

    /**
     * Retrieves an authorized workspace by ID.
     */
    @GetMapping("/api/workspaces/{workspaceId}")
    public ResponseEntity<ApiResponse<WorkspaceResponse>> getWorkspace(
            @PathVariable UUID workspaceId,
            Authentication authentication
    ) {
        WorkspaceResponse response = workspaceService.getWorkspaceById(workspaceId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workspace retrieved successfully",
                response
        ));
    }

    /**
     * Updates permitted workspace settings (name).
     */
    @PatchMapping("/api/workspaces/{workspaceId}")
    public ResponseEntity<ApiResponse<WorkspaceResponse>> updateWorkspace(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody UpdateWorkspaceRequest request,
            Authentication authentication
    ) {
        WorkspaceResponse response = workspaceService.updateWorkspace(workspaceId, request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workspace updated successfully",
                response
        ));
    }

    /**
     * Lists members of an authorized workspace.
     */
    @GetMapping("/api/workspaces/{workspaceId}/members")
    public ResponseEntity<ApiResponse<List<WorkspaceMemberResponse>>> getWorkspaceMembers(
            @PathVariable UUID workspaceId,
            Authentication authentication
    ) {
        List<WorkspaceMemberResponse> members = workspaceService.getWorkspaceMembers(workspaceId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workspace members retrieved successfully",
                members
        ));
    }

    /**
     * Invites a member to the workspace.
     */
    @PostMapping("/api/workspaces/{workspaceId}/invitations")
    public ResponseEntity<ApiResponse<WorkspaceInvitationResponse>> inviteMember(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody InviteMemberRequest request,
            Authentication authentication
    ) {
        WorkspaceInvitationResponse response = workspaceService.inviteMember(workspaceId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Invitation sent successfully",
                response
        ));
    }

    /**
     * Accepts a workspace invitation.
     */
    @PostMapping("/api/invitations/accept")
    public ResponseEntity<ApiResponse<WorkspaceResponse>> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request,
            Authentication authentication
    ) {
        WorkspaceResponse response = workspaceService.acceptInvitation(request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Invitation accepted successfully",
                response
        ));
    }

    /**
     * Updates an authorized member's role.
     */
    @PatchMapping("/api/workspaces/{workspaceId}/members/{userId}")
    public ResponseEntity<ApiResponse<WorkspaceMemberResponse>> updateMemberRole(
            @PathVariable UUID workspaceId,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateMemberRoleRequest request,
            Authentication authentication
    ) {
        WorkspaceMemberResponse response = workspaceService.updateMemberRole(workspaceId, userId, request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Member role updated successfully",
                response
        ));
    }

    /**
     * Removes a member from the workspace.
     */
    @DeleteMapping("/api/workspaces/{workspaceId}/members/{userId}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable UUID workspaceId,
            @PathVariable UUID userId,
            Authentication authentication
    ) {
        workspaceService.removeMember(workspaceId, userId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Member removed successfully",
                null
        ));
    }

    /**
     * Transfers workspace ownership to another active member.
     */
    @PostMapping("/api/workspaces/{workspaceId}/transfer-ownership")
    public ResponseEntity<ApiResponse<WorkspaceResponse>> transferOwnership(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody TransferOwnershipRequest request,
            Authentication authentication
    ) {
        WorkspaceResponse response = workspaceService.transferOwnership(workspaceId, request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Workspace ownership transferred successfully",
                response
        ));
    }
}
