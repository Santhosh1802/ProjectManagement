package com.Santhosh1802.ProjectManagement.workspace;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.auth.exception.InvalidTokenException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.auth.service.EmailService;
import com.Santhosh1802.ProjectManagement.platform.security.TokenSecurityUtil;
import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import com.Santhosh1802.ProjectManagement.workspace.dto.AcceptInvitationRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.CreateOrganizationRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.InviteMemberRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.TransferOwnershipRequest;
import com.Santhosh1802.ProjectManagement.workspace.dto.WorkspaceResponse;
import com.Santhosh1802.ProjectManagement.workspace.entity.InvitationStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceInvitation;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMemberStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType;
import com.Santhosh1802.ProjectManagement.workspace.exception.DuplicateMembershipException;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceInvitationRepository;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceRepository;
import com.Santhosh1802.ProjectManagement.workspace.service.WorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Mock
    private WorkspaceInvitationRepository workspaceInvitationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private Authentication authentication;

    private WorkspaceService workspaceService;
    private User testUser;
    private User memberUser;

    @BeforeEach
    void setUp() {
        workspaceService = new WorkspaceService(
                workspaceRepository,
                workspaceMemberRepository,
                workspaceInvitationRepository,
                userRepository,
                emailService,
                "http://localhost:4321"
        );

        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setEmail("owner@test.com");
        testUser.setFirstName("Alice");
        testUser.setLastName("Owner");
        testUser.setUserRole(UserRole.USER);

        memberUser = new User();
        memberUser.setId(UUID.randomUUID());
        memberUser.setEmail("member@test.com");
        memberUser.setFirstName("Bob");
        memberUser.setLastName("Member");
        memberUser.setUserRole(UserRole.USER);

        lenient().when(authentication.isAuthenticated()).thenReturn(true);
    }

    @Test
    @DisplayName("provisionPersonalWorkspace returns existing workspace if already present")
    void provisionPersonalWorkspace_existing() {
        Workspace existing = Workspace.builder()
                .id(UUID.randomUUID())
                .name("Alice's Personal Workspace")
                .workspaceType(WorkspaceType.PERSONAL)
                .owner(testUser)
                .build();

        when(workspaceRepository.findByOwnerIdAndWorkspaceType(testUser.getId(), WorkspaceType.PERSONAL))
                .thenReturn(Optional.of(existing));

        Workspace result = workspaceService.provisionPersonalWorkspace(testUser);

        assertThat(result).isSameAs(existing);
        verify(workspaceRepository, never()).save(any());
        verify(workspaceMemberRepository, never()).save(any());
    }

    @Test
    @DisplayName("provisionPersonalWorkspace creates workspace and member idempotently when missing")
    void provisionPersonalWorkspace_new() {
        when(workspaceRepository.findByOwnerIdAndWorkspaceType(testUser.getId(), WorkspaceType.PERSONAL))
                .thenReturn(Optional.empty());
        when(workspaceRepository.save(any(Workspace.class))).thenAnswer(i -> {
            Workspace w = i.getArgument(0);
            w.setId(UUID.randomUUID());
            return w;
        });

        Workspace result = workspaceService.provisionPersonalWorkspace(testUser);

        assertThat(result).isNotNull();
        assertThat(result.getWorkspaceType()).isEqualTo(WorkspaceType.PERSONAL);
        assertThat(result.getName()).isEqualTo("Alice's Personal Workspace");
        verify(workspaceRepository).save(any(Workspace.class));
        verify(workspaceMemberRepository).save(any(WorkspaceMember.class));
    }

    @Test
    @DisplayName("createOrganization creates organization workspace and adds owner as member")
    void createOrganization_success() {
        when(authentication.getName()).thenReturn(testUser.getEmail());
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(workspaceRepository.save(any(Workspace.class))).thenAnswer(i -> {
            Workspace w = i.getArgument(0);
            w.setId(UUID.randomUUID());
            return w;
        });

        CreateOrganizationRequest request = new CreateOrganizationRequest("Acme Corp");
        WorkspaceResponse response = workspaceService.createOrganization(request, authentication);

        assertThat(response).isNotNull();
        assertThat(response.getName()).isEqualTo("Acme Corp");
        assertThat(response.getWorkspaceType()).isEqualTo(WorkspaceType.ORGANIZATION);
        assertThat(response.getCurrentUserRole()).isEqualTo(WorkspaceRole.OWNER);
        verify(workspaceMemberRepository).save(any(WorkspaceMember.class));
    }

    @Test
    @DisplayName("inviteMember rejects invitation to personal workspace")
    void inviteMember_rejectPersonalWorkspace() {
        Workspace personal = Workspace.builder()
                .id(UUID.randomUUID())
                .name("Alice's Personal Workspace")
                .workspaceType(WorkspaceType.PERSONAL)
                .owner(testUser)
                .build();

        when(authentication.getName()).thenReturn(testUser.getEmail());
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(workspaceRepository.findById(personal.getId())).thenReturn(Optional.of(personal));

        InviteMemberRequest request = new InviteMemberRequest("someone@test.com", WorkspaceRole.MEMBER);

        assertThatThrownBy(() -> workspaceService.inviteMember(personal.getId(), request, authentication))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot invite members to a personal workspace");
    }

    @Test
    @DisplayName("inviteMember throws DuplicateMembershipException if user is already an active member")
    void inviteMember_duplicateMember() {
        Workspace org = Workspace.builder()
                .id(UUID.randomUUID())
                .name("Acme Corp")
                .workspaceType(WorkspaceType.ORGANIZATION)
                .owner(testUser)
                .build();

        WorkspaceMember activeMember = WorkspaceMember.builder()
                .workspace(org)
                .user(memberUser)
                .role(WorkspaceRole.MEMBER)
                .status(WorkspaceMemberStatus.ACTIVE)
                .build();

        when(authentication.getName()).thenReturn(testUser.getEmail());
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(workspaceRepository.findById(org.getId())).thenReturn(Optional.of(org));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserEmail(org.getId(), memberUser.getEmail()))
                .thenReturn(Optional.of(activeMember));

        InviteMemberRequest request = new InviteMemberRequest(memberUser.getEmail(), WorkspaceRole.MEMBER);

        assertThatThrownBy(() -> workspaceService.inviteMember(org.getId(), request, authentication))
                .isInstanceOf(DuplicateMembershipException.class);
    }

    @Test
    @DisplayName("acceptInvitation successfully activates membership and marks invite ACCEPTED")
    void acceptInvitation_success() {
        String rawToken = "invitation-secret-token-12345";
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);

        Workspace org = Workspace.builder()
                .id(UUID.randomUUID())
                .name("Acme Corp")
                .workspaceType(WorkspaceType.ORGANIZATION)
                .owner(testUser)
                .build();

        WorkspaceInvitation invitation = WorkspaceInvitation.builder()
                .id(UUID.randomUUID())
                .workspace(org)
                .inviter(testUser)
                .invitedEmail(memberUser.getEmail())
                .role(WorkspaceRole.MEMBER)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
                .status(InvitationStatus.PENDING)
                .build();

        when(authentication.getName()).thenReturn(memberUser.getEmail());
        when(userRepository.findByEmail(memberUser.getEmail())).thenReturn(Optional.of(memberUser));
        when(workspaceInvitationRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(invitation));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(org.getId(), memberUser.getId()))
                .thenReturn(Optional.empty());

        AcceptInvitationRequest request = new AcceptInvitationRequest(rawToken);
        WorkspaceResponse response = workspaceService.acceptInvitation(request, authentication);

        assertThat(response).isNotNull();
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        verify(workspaceMemberRepository).save(any(WorkspaceMember.class));
    }

    @Test
    @DisplayName("acceptInvitation rejects when token is expired")
    void acceptInvitation_expired() {
        String rawToken = "expired-token-123";
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);

        Workspace org = Workspace.builder().id(UUID.randomUUID()).build();
        WorkspaceInvitation invitation = WorkspaceInvitation.builder()
                .workspace(org)
                .invitedEmail(memberUser.getEmail())
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .status(InvitationStatus.PENDING)
                .build();

        when(authentication.getName()).thenReturn(memberUser.getEmail());
        when(userRepository.findByEmail(memberUser.getEmail())).thenReturn(Optional.of(memberUser));
        when(workspaceInvitationRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(invitation));

        AcceptInvitationRequest request = new AcceptInvitationRequest(rawToken);
        assertThatThrownBy(() -> workspaceService.acceptInvitation(request, authentication))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    @DisplayName("removeMember rejects removing the last owner")
    void removeMember_lastOwner() {
        Workspace org = Workspace.builder()
                .id(UUID.randomUUID())
                .name("Acme Corp")
                .owner(testUser)
                .build();

        WorkspaceMember ownerMember = WorkspaceMember.builder()
                .workspace(org)
                .user(testUser)
                .role(WorkspaceRole.OWNER)
                .status(WorkspaceMemberStatus.ACTIVE)
                .build();

        when(authentication.getName()).thenReturn(testUser.getEmail());
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(workspaceRepository.findById(org.getId())).thenReturn(Optional.of(org));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(org.getId(), testUser.getId()))
                .thenReturn(Optional.of(ownerMember));
        when(workspaceMemberRepository.countByWorkspaceIdAndRole(org.getId(), WorkspaceRole.OWNER))
                .thenReturn(1L);

        assertThatThrownBy(() -> workspaceService.removeMember(org.getId(), testUser.getId(), authentication))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot remove the last owner");
    }

    @Test
    @DisplayName("transferOwnership updates owner reference and promotes member")
    void transferOwnership_success() {
        Workspace org = Workspace.builder()
                .id(UUID.randomUUID())
                .name("Acme Corp")
                .owner(testUser)
                .build();

        WorkspaceMember currentOwnerMember = WorkspaceMember.builder()
                .workspace(org)
                .user(testUser)
                .role(WorkspaceRole.OWNER)
                .status(WorkspaceMemberStatus.ACTIVE)
                .build();

        WorkspaceMember targetMember = WorkspaceMember.builder()
                .workspace(org)
                .user(memberUser)
                .role(WorkspaceRole.MEMBER)
                .status(WorkspaceMemberStatus.ACTIVE)
                .build();

        when(authentication.getName()).thenReturn(testUser.getEmail());
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        when(workspaceRepository.findById(org.getId())).thenReturn(Optional.of(org));
        when(userRepository.findById(memberUser.getId())).thenReturn(Optional.of(memberUser));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(org.getId(), memberUser.getId()))
                .thenReturn(Optional.of(targetMember));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(org.getId(), testUser.getId()))
                .thenReturn(Optional.of(currentOwnerMember));
        when(workspaceRepository.save(any(Workspace.class))).thenReturn(org);

        TransferOwnershipRequest request = new TransferOwnershipRequest(memberUser.getId());
        WorkspaceResponse response = workspaceService.transferOwnership(org.getId(), request, authentication);

        assertThat(response).isNotNull();
        assertThat(targetMember.getRole()).isEqualTo(WorkspaceRole.OWNER);
        assertThat(currentOwnerMember.getRole()).isEqualTo(WorkspaceRole.ADMIN);
        assertThat(org.getOwner()).isEqualTo(memberUser);
    }
}
