package com.Santhosh1802.ProjectManagement.gitops.repository;

import com.Santhosh1802.ProjectManagement.gitops.entity.GitLinkType;
import com.Santhosh1802.ProjectManagement.gitops.entity.TaskGitLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskGitLinkRepository extends JpaRepository<TaskGitLink, UUID> {

    List<TaskGitLink> findByTaskIdOrderByUpdatedAtDesc(UUID taskId);

    Optional<TaskGitLink> findByTaskIdAndLinkTypeAndExternalId(
            UUID taskId,
            GitLinkType linkType,
            String externalId
    );

    Optional<TaskGitLink> findByIdAndTaskId(UUID id, UUID taskId);
}
