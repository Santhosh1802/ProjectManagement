package com.Santhosh1802.ProjectManagement.vibecoding.repository;

import com.Santhosh1802.ProjectManagement.vibecoding.entity.AiAgentRun;
import com.Santhosh1802.ProjectManagement.vibecoding.entity.AiVerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AiAgentRunRepository extends JpaRepository<AiAgentRun, UUID> {

    List<AiAgentRun> findByTaskIdOrderByCreatedAtDesc(UUID taskId);

    Optional<AiAgentRun> findByIdAndTaskId(UUID id, UUID taskId);

    long countByProjectId(UUID projectId);

    long countByProjectIdAndVerificationStatus(UUID projectId, AiVerificationStatus status);

    @Query("SELECT COALESCE(SUM(r.tokensUsed), 0) FROM AiAgentRun r WHERE r.project.id = :projectId")
    long sumTokensUsedByProjectId(@Param("projectId") UUID projectId);

    @Query("SELECT COALESCE(SUM(r.estimatedCostUsd), 0) FROM AiAgentRun r WHERE r.project.id = :projectId")
    BigDecimal sumEstimatedCostByProjectId(@Param("projectId") UUID projectId);
}
