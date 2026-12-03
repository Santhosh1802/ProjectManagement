package com.Santhosh1802.ProjectManagement.vibecoding.repository;

import com.Santhosh1802.ProjectManagement.vibecoding.entity.ProjectAiConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProjectAiConfigRepository extends JpaRepository<ProjectAiConfig, UUID> {
    Optional<ProjectAiConfig> findByProjectId(UUID projectId);
}
