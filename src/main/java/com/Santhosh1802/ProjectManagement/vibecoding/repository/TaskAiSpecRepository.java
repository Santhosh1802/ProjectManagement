package com.Santhosh1802.ProjectManagement.vibecoding.repository;

import com.Santhosh1802.ProjectManagement.vibecoding.entity.AiReviewGateStatus;
import com.Santhosh1802.ProjectManagement.vibecoding.entity.TaskAiSpec;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TaskAiSpecRepository extends JpaRepository<TaskAiSpec, UUID> {
    Optional<TaskAiSpec> findByTaskId(UUID taskId);
    long countByProjectIdAndReviewGateStatus(UUID projectId, AiReviewGateStatus status);
}
