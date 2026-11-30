package com.Santhosh1802.ProjectManagement.workspace.service;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.auth.exception.InvalidTokenException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.auth.service.EmailService;
import com.Santhosh1802.ProjectManagement.platform.security.TokenSecurityUtil;
import com.Santhosh1802.ProjectManagement.workspace.dto.AcceptInvitationRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.CreateOrganizationRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.InviteMemberRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.TransferOwnershipRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.UpdateMemberRoleRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.UpdateWorkspaceRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.WorkspaceInvitationResponse;
import com.Santhosh1802.ProjectManagement.workspace.dto.WorkspaceMemberResponse;
import com.Santhosh1802.ProjectManagement.workspace.dto.WorkspaceResponse;
import com.Santhosh1802.ProjectManagement.workspace.entity.InvitationStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.PlanTier;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceInvitation;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMemberStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType;
import com.Santhosh1802.ProjectManagement.workspace.exception.DuplicateMembershipException;
import com.Santhosh1802.ProjectManagement.workspace.exception.WorkspaceNotFoundException;
import com.Santhosh1802.ProjectManagement.workspace.entity.PlanTier;
import com.Santhosh1802.ProjectManagement.workspace.exception.QuotaExceededException;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceInvitationRepository;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class WorkspaceService {

    private static final Duration INVITATION_EXPIRY = Duration.ofDays(7);

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceInvitationRepository workspaceInvitationRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final String frontendUrl;
    private final com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService;

    public WorkspaceService(
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            WorkspaceInvitationRepository workspaceInvitationRepository,
            UserRepository userRepository,
            EmailService emailService,
            String frontendUrl
    ) {
        this(workspaceRepository, workspaceMemberRepository, workspaceInvitationRepository, userRepository, emailService, frontendUrl, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public WorkspaceService(
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            WorkspaceInvitationRepository workspaceInvitationRepository,
            UserRepository userRepository,
            EmailService emailService,
            @Value("${app.frontend.url:http://localhost:4321}") String frontendUrl,
            @org.springframework.beans.factory.annotation.Autowired(required = false) com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService
    ) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.workspaceInvitationRepository = workspaceInvitationRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.accessPolicyService = accessPolicyService;
    }

    private User getAuthenticatedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
    }

    /**
     * Ensures the user has a personal workspace provisioned idempotently.
     */
    public Workspace provisionPersonalWorkspace(User user) {
        Optional<Workspace> existing = workspaceRepository.findByOwnerIdAndWorkspaceType(user.getId(), WorkspaceType.PERSONAL);
        if (existing.isPresent()) {
            return existing.get();
        }

        String name = (user.getFirstName() != null && !user.getFirstName().isBlank())
                ? user.getFirstName() + "'s Personal Workspace"
                : "Personal Workspace";

        Workspace workspace = Workspace.builder()
                .name(name)
                .workspaceType(WorkspaceType.PERSONAL)
                .owner(user)
                .status(WorkspaceStatus.ACTIVE)
                .build();

        Workspace savedWorkspace = workspaceRepository.save(workspace);

        WorkspaceMember member = WorkspaceMember.builder()
                .workspace(savedWorkspace)
                .user(user)
                .role(WorkspaceRole.OWNER)
                .status(WorkspaceMemberStatus.ACTIVE)
                .build();
        workspaceMemberRepository.save(member);

        return savedWorkspace;
    }

    @Transactional(readOnly = true)
    public List<WorkspaceResponse> getAccessibleWorkspaces(Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        provisionPersonalWorkspace(user);

        List<Workspace> workspaces = workspaceRepository.findAccessibleWorkspacesByUserId(user.getId());
        return workspaces.stream()
                .map(w -> toWorkspaceResponse(w, user.getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkspaceResponse getWorkspaceById(UUID workspaceId, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found"));

        if (!canUserAccessWorkspace(workspace, user.getId())) {
            throw new AccessDeniedException("You are not authorized to access this workspace");
        }

        return toWorkspaceResponse(workspace, user.getId());
    }

    public WorkspaceResponse createOrganization(CreateOrganizationRequest request, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);

        Workspace workspace = Workspace.builder()
                .name(request.getName().trim())
                .workspaceType(WorkspaceType.ORGANIZATION)
                .owner(user)
                .status(WorkspaceStatus.ACTIVE)
                .build();

        Workspace saved = workspaceRepository.save(workspace);

        WorkspaceMember ownerMember = WorkspaceMember.builder()
                .workspace(saved)
                .user(user)
                .role(WorkspaceRole.OWNER)
                .status(WorkspaceMemberStatus.ACTIVE)
                .build();
        workspaceMemberRepository.save(ownerMember);

        return toWorkspaceResponse(saved, user.getId());
    }

    public WorkspaceResponse updateWorkspace(UUID workspaceId, UpdateWorkspaceRequest request, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found"));

        if (!isWorkspaceAdminOrOwner(workspace, user.getId())) {
            throw new AccessDeniedException("Only workspace owners and admins can update settings");
        }

        workspace.setName(request.getName().trim());
        Workspace updated = workspaceRepository.save(workspace);
        return toWorkspaceResponse(updated, user.getId());
    }

    @Transactional(readOnly = true)
    public List<WorkspaceMemberResponse> getWorkspaceMembers(UUID workspaceId, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found"));

        if (!canUserAccessWorkspace(workspace, user.getId())) {
            throw new AccessDeniedException("You are not authorized to view members of this workspace");
        }

        return workspaceMemberRepository.findByWorkspaceId(workspaceId).stream()
                .map(this::toWorkspaceMemberResponse)
                .toList();
    }

    public WorkspaceInvitationResponse inviteMember(UUID workspaceId, InviteMemberRequest request, Authentication authentication) {
        User inviter = getAuthenticatedUser(authentication);
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found"));

        if (!isWorkspaceAdminOrOwner(workspace, inviter.getId())) {
            throw new AccessDeniedException("Only owners and admins can invite members");
        }

        if (workspace.getWorkspaceType() == WorkspaceType.PERSONAL) {
            throw new IllegalArgumentException("Cannot invite members to a personal workspace");
        }

        assertMemberQuotaAvailable(workspace);

        String normalizedEmail = request.getEmail().trim().toLowerCase();

        // Check if already an active member
        Optional<WorkspaceMember> existingMember = workspaceMemberRepository.findByWorkspaceIdAndUserEmail(workspaceId, normalizedEmail);
        if (existingMember.isPresent() && existingMember.get().getStatus() == WorkspaceMemberStatus.ACTIVE) {
            throw new DuplicateMembershipException("User is already an active member of this organization");
        }

        // Generate secure 32-byte token
        String rawToken = TokenSecurityUtil.generateSecureToken();
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);
        Instant expiresAt = Instant.now().plus(INVITATION_EXPIRY);

        // Check for existing pending invitation
        Optional<WorkspaceInvitation> existingInvite = workspaceInvitationRepository.findByWorkspaceIdAndInvitedEmailAndStatus(
                workspaceId, normalizedEmail, InvitationStatus.PENDING);

        WorkspaceInvitation invitation;
        if (existingInvite.isPresent()) {
            invitation = existingInvite.get();
            invitation.setTokenHash(tokenHash);
            invitation.setRole(request.getRole());
            invitation.setExpiresAt(expiresAt);
            invitation.setInviter(inviter);
        } else {
            invitation = WorkspaceInvitation.builder()
                    .workspace(workspace)
                    .inviter(inviter)
                    .invitedEmail(normalizedEmail)
                    .role(request.getRole())
                    .tokenHash(tokenHash)
                    .expiresAt(expiresAt)
                    .status(InvitationStatus.PENDING)
                    .build();
        }

        WorkspaceInvitation saved = workspaceInvitationRepository.save(invitation);

        String inviterName = (inviter.getFirstName() != null) ? inviter.getFirstName() : inviter.getEmail();
        emailService.sendWorkspaceInvitationEmail(normalizedEmail, workspace.getName(), inviterName, rawToken);

        String inviteLink = frontendUrl + "/invite/accept?token=" + rawToken;

        return WorkspaceInvitationResponse.builder()
                .id(saved.getId())
                .workspaceId(workspace.getId())
                .workspaceName(workspace.getName())
                .invitedEmail(saved.getInvitedEmail())
                .role(saved.getRole())
                .status(saved.getStatus())
                .expiresAt(saved.getExpiresAt())
                .createdAt(saved.getCreatedAt())
                .invitationLink(inviteLink)
                .build();
    }

    public WorkspaceResponse acceptInvitation(AcceptInvitationRequest request, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        String tokenHash = TokenSecurityUtil.hashToken(request.getToken().trim());

        WorkspaceInvitation invitation = workspaceInvitationRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired invitation token"));

        if (invitation.getStatus() != InvitationStatus.PENDING || invitation.isExpired()) {
            throw new InvalidTokenException("This invitation is no longer valid or has expired");
        }

        if (!user.getEmail().equalsIgnoreCase(invitation.getInvitedEmail())) {
            throw new AccessDeniedException("This invitation was sent to " + invitation.getInvitedEmail()
                    + ". Please sign in with that email to accept.");
        }

        Workspace workspace = invitation.getWorkspace();

        // Check if already member
        Optional<WorkspaceMember> existingMember = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspace.getId(), user.getId());
        if (existingMember.isPresent()) {
            WorkspaceMember member = existingMember.get();
            member.setStatus(WorkspaceMemberStatus.ACTIVE);
            workspaceMemberRepository.save(member);
        } else {
            WorkspaceMember newMember = WorkspaceMember.builder()
                    .workspace(workspace)
                    .user(user)
                    .role(invitation.getRole())
                    .status(WorkspaceMemberStatus.ACTIVE)
                    .build();
            workspaceMemberRepository.save(newMember);
        }

        invitation.setStatus(InvitationStatus.ACCEPTED);
        workspaceInvitationRepository.save(invitation);

        return toWorkspaceResponse(workspace, user.getId());
    }

    public WorkspaceMemberResponse updateMemberRole(UUID workspaceId, UUID targetUserId, UpdateMemberRoleRequest request, Authentication authentication) {
        User caller = getAuthenticatedUser(authentication);
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found"));

        if (!isWorkspaceOwner(workspace, caller.getId())) {
            throw new AccessDeniedException("Only the workspace owner can update member roles");
        }

        if (workspace.getOwner().getId().equals(targetUserId)) {
            throw new IllegalArgumentException("Cannot change the workspace owner's role directly. Use ownership transfer.");
        }

        WorkspaceMember member = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found in workspace"));

        member.setRole(request.getRole());
        WorkspaceMember updated = workspaceMemberRepository.save(member);
        return toWorkspaceMemberResponse(updated);
    }

    public void removeMember(UUID workspaceId, UUID targetUserId, Authentication authentication) {
        User caller = getAuthenticatedUser(authentication);
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found"));

        boolean isSelf = caller.getId().equals(targetUserId);
        boolean isOwner = isWorkspaceOwner(workspace, caller.getId());
        boolean isAdmin = isWorkspaceAdmin(workspace, caller.getId());

        if (!isSelf && !isOwner && !isAdmin) {
            throw new AccessDeniedException("You are not authorized to remove members from this workspace");
        }

        WorkspaceMember member = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found in workspace"));

        // If trying to remove an owner, verify there's another owner
        if (member.getRole() == WorkspaceRole.OWNER || workspace.getOwner().getId().equals(targetUserId)) {
            long ownerCount = workspaceMemberRepository.countByWorkspaceIdAndRole(workspaceId, WorkspaceRole.OWNER);
            if (ownerCount <= 1) {
                throw new IllegalArgumentException("Cannot remove the last owner of the workspace without transferring ownership");
            }
        }

        // An admin cannot remove an owner or another admin
        if (isAdmin && !isOwner && !isSelf) {
            if (member.getRole() == WorkspaceRole.OWNER || member.getRole() == WorkspaceRole.ADMIN) {
                throw new AccessDeniedException("Admins can only remove regular members");
            }
        }

        workspaceMemberRepository.deleteByWorkspaceIdAndUserId(workspaceId, targetUserId);
    }

    public WorkspaceResponse transferOwnership(UUID workspaceId, TransferOwnershipRequest request, Authentication authentication) {
        User currentOwner = getAuthenticatedUser(authentication);
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found"));

        if (!isWorkspaceOwner(workspace, currentOwner.getId())) {
            throw new AccessDeniedException("Only the current workspace owner can transfer ownership");
        }

        User newOwner = userRepository.findById(request.getNewOwnerId())
                .orElseThrow(() -> new UserNotFoundException("Target user not found"));

        WorkspaceMember targetMember = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, newOwner.getId())
                .orElseThrow(() -> new IllegalArgumentException("Target user is not an active member of this workspace"));

        // Update target member to OWNER
        targetMember.setRole(WorkspaceRole.OWNER);
        workspaceMemberRepository.save(targetMember);

        // Update former owner member to ADMIN
        workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, currentOwner.getId())
                .ifPresent(m -> {
                    m.setRole(WorkspaceRole.ADMIN);
                    workspaceMemberRepository.save(m);
                });

        // Update workspace owner reference
        workspace.setOwner(newOwner);
        Workspace updated = workspaceRepository.save(workspace);

        return toWorkspaceResponse(updated, currentOwner.getId());
    }

    /**
     * Resolves the active workspace context safely.
     * If requestedWorkspaceId is provided, validates caller has access.
     * Otherwise, defaults to user's personal workspace.
     */
    public Workspace resolveActiveWorkspace(UUID requestedWorkspaceId, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        if (requestedWorkspaceId != null) {
            Workspace workspace = workspaceRepository.findById(requestedWorkspaceId)
                    .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found"));
            if (!canUserAccessWorkspace(workspace, user.getId())) {
                throw new AccessDeniedException("Access denied to requested workspace");
            }
            if (workspace.getStatus() != WorkspaceStatus.ACTIVE) {
                throw new AccessDeniedException("Workspace is currently " + workspace.getStatus().name().toLowerCase());
            }
            return workspace;
        }
        return provisionPersonalWorkspace(user);
    }

    public void assertProjectQuotaAvailable(Workspace workspace) {
        if (workspace == null) {
            return;
        }
        PlanTier plan = workspace.getPlanTier() != null ? workspace.getPlanTier() : PlanTier.FREE;
        int maxProjects = accessPolicyService != null ? accessPolicyService.getMaxProjectsForPlan(plan) : plan.getMaxProjects();
        if (maxProjects > 0) {
            long currentProjects = workspaceRepository.countProjectsByWorkspaceId(workspace.getId());
            if (currentProjects >= maxProjects) {
                throw new QuotaExceededException(
                        "Workspace has reached the " + plan.name() + " plan limit of " + maxProjects + " projects. Upgrade plan to create more."
                );
            }
        }
    }

    public void assertMemberQuotaAvailable(Workspace workspace) {
        if (workspace == null) {
            return;
        }
        PlanTier plan = workspace.getPlanTier() != null ? workspace.getPlanTier() : PlanTier.FREE;
        int maxMembers = accessPolicyService != null ? accessPolicyService.getMaxMembersForPlan(plan) : plan.getMaxMembers();
        if (maxMembers > 0) {
            long currentMembers = workspaceMemberRepository.countByWorkspaceId(workspace.getId());
            if (currentMembers >= maxMembers) {
                throw new QuotaExceededException(
                        "Workspace has reached the " + plan.name() + " plan limit of " + maxMembers + " members. Upgrade plan to invite more."
                );
            }
        }
    }

    private boolean canUserAccessWorkspace(Workspace workspace, UUID userId) {
        if (workspace.getOwner().getId().equals(userId)) {
            return true;
        }
        return workspaceMemberRepository.existsByWorkspaceIdAndUserIdAndStatus(workspace.getId(), userId, WorkspaceMemberStatus.ACTIVE);
    }

    private boolean isWorkspaceAdminOrOwner(Workspace workspace, UUID userId) {
        if (workspace.getOwner().getId().equals(userId)) {
            return true;
        }
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspace.getId(), userId)
                .filter(m -> m.getStatus() == WorkspaceMemberStatus.ACTIVE &&
                        (m.getRole() == WorkspaceRole.OWNER || m.getRole() == WorkspaceRole.ADMIN))
                .isPresent();
    }

    private boolean isWorkspaceOwner(Workspace workspace, UUID userId) {
        return workspace.getOwner().getId().equals(userId);
    }

    private boolean isWorkspaceAdmin(Workspace workspace, UUID userId) {
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspace.getId(), userId)
                .filter(m -> m.getStatus() == WorkspaceMemberStatus.ACTIVE && m.getRole() == WorkspaceRole.ADMIN)
                .isPresent();
    }

    private WorkspaceResponse toWorkspaceResponse(Workspace workspace, UUID currentUserId) {
        WorkspaceRole currentRole = WorkspaceRole.MEMBER;
        if (workspace.getOwner().getId().equals(currentUserId)) {
            currentRole = WorkspaceRole.OWNER;
        } else {
            Optional<WorkspaceMember> member = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspace.getId(), currentUserId);
            if (member.isPresent()) {
                currentRole = member.get().getRole();
            }
        }

        long memberCount = workspaceMemberRepository.countByWorkspaceId(workspace.getId());
        long projectCount = workspaceRepository.countProjectsByWorkspaceId(workspace.getId());

        String ownerName = (workspace.getOwner().getFirstName() != null ? workspace.getOwner().getFirstName() : "") +
                (workspace.getOwner().getLastName() != null ? " " + workspace.getOwner().getLastName() : "");
        if (ownerName.isBlank()) {
            ownerName = workspace.getOwner().getEmail();
        }

        PlanTier plan = workspace.getPlanTier() != null ? workspace.getPlanTier() : PlanTier.FREE;
        int maxProjects = accessPolicyService != null ? accessPolicyService.getMaxProjectsForPlan(plan) : plan.getMaxProjects();
        int maxMembers = accessPolicyService != null ? accessPolicyService.getMaxMembersForPlan(plan) : plan.getMaxMembers();
        int maxWorkflowRules = accessPolicyService != null ? accessPolicyService.getMaxWorkflowRulesForPlan(plan) : plan.getMaxWorkflowRules();
        return WorkspaceResponse.builder()
                .id(workspace.getId())
                .name(workspace.getName())
                .workspaceType(workspace.getWorkspaceType())
                .ownerId(workspace.getOwner().getId())
                .ownerName(ownerName.trim())
                .status(workspace.getStatus())
                .planTier(plan)
                .maxProjects(maxProjects)
                .maxMembers(maxMembers)
                .maxWorkflowRules(maxWorkflowRules)
                .currentUserRole(currentRole)
                .memberCount(memberCount > 0 ? memberCount : 1)
                .projectCount(projectCount)
                .createdAt(workspace.getCreatedAt())
                .build();
    }

    private WorkspaceMemberResponse toWorkspaceMemberResponse(WorkspaceMember member) {
        return WorkspaceMemberResponse.builder()
                .id(member.getId())
                .userId(member.getUser().getId())
                .email(member.getUser().getEmail())
                .firstName(member.getUser().getFirstName())
                .lastName(member.getUser().getLastName())
                .role(member.getRole())
                .status(member.getStatus())
                .joinedAt(member.getJoinedAt())
                .build();
    }
}
