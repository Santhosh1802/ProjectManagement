package com.Santhosh1802.ProjectManagement.workspace.repository;

import com.Santhosh1802.ProjectManagement.workspace.entity.InvitationStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkspaceInvitationRepository extends JpaRepository<WorkspaceInvitation, UUID> {

    Optional<WorkspaceInvitation> findByTokenHash(String tokenHash);

    List<WorkspaceInvitation> findByWorkspaceIdAndStatus(UUID workspaceId, InvitationStatus status);

    Optional<WorkspaceInvitation> findByWorkspaceIdAndInvitedEmailAndStatus(UUID workspaceId, String invitedEmail, InvitationStatus status);

    boolean existsByWorkspaceIdAndInvitedEmailAndStatus(UUID workspaceId, String invitedEmail, InvitationStatus status);
}
