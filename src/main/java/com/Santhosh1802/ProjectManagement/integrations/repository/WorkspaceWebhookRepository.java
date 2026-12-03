package com.Santhosh1802.ProjectManagement.integrations.repository;

import com.Santhosh1802.ProjectManagement.integrations.entity.WorkspaceWebhook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkspaceWebhookRepository extends JpaRepository<WorkspaceWebhook, UUID> {
    List<WorkspaceWebhook> findByWorkspaceIdOrderByCreatedAtDesc(UUID workspaceId);
    List<WorkspaceWebhook> findByWorkspaceIdAndActiveTrue(UUID workspaceId);
    Optional<WorkspaceWebhook> findByIdAndWorkspaceId(UUID id, UUID workspaceId);
}
