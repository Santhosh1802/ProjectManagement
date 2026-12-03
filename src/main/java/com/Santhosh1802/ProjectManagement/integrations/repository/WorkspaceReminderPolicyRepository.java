package com.Santhosh1802.ProjectManagement.integrations.repository;

import com.Santhosh1802.ProjectManagement.integrations.entity.WorkspaceReminderPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkspaceReminderPolicyRepository extends JpaRepository<WorkspaceReminderPolicy, UUID> {
    Optional<WorkspaceReminderPolicy> findByWorkspaceId(UUID workspaceId);
}
