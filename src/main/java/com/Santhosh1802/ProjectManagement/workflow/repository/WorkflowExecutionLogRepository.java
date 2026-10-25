package com.Santhosh1802.ProjectManagement.workflow.repository;

import com.Santhosh1802.ProjectManagement.workflow.entity.WorkflowExecutionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WorkflowExecutionLogRepository extends JpaRepository<WorkflowExecutionLog, UUID> {

    List<WorkflowExecutionLog> findTop20ByRuleIdOrderByExecutedAtDesc(UUID ruleId);

    Page<WorkflowExecutionLog> findByProjectIdOrderByExecutedAtDesc(UUID projectId, Pageable pageable);

    Page<WorkflowExecutionLog> findByRuleIdOrderByExecutedAtDesc(UUID ruleId, Pageable pageable);
}
