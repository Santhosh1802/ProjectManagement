package com.Santhosh1802.ProjectManagement.gitops.repository;

import com.Santhosh1802.ProjectManagement.gitops.entity.GitProvider;
import com.Santhosh1802.ProjectManagement.gitops.entity.ProjectGitRepository;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectGitRepositoryRepository extends JpaRepository<ProjectGitRepository, UUID> {

    List<ProjectGitRepository> findByProjectIdOrderByCreatedAtDesc(UUID projectId);

    List<ProjectGitRepository> findByProviderAndRepoFullNameIgnoreCaseAndIsActiveTrue(
            GitProvider provider,
            String repoFullName
    );

    Optional<ProjectGitRepository> findByIdAndProjectId(UUID id, UUID projectId);
}
