package com.Santhosh1802.ProjectManagement.workflow.repository;

import com.Santhosh1802.ProjectManagement.workflow.entity.RuleTriggerType;
import com.Santhosh1802.ProjectManagement.workflow.entity.WorkflowRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WorkflowRuleRepository extends JpaRepository<WorkflowRule, UUID> {

    List<WorkflowRule> findByProjectIdOrderByCreatedAtDesc(UUID projectId);

    List<WorkflowRule> findByProjectIdAndIsEnabledTrue(UUID projectId);

    List<WorkflowRule> findByProjectIdAndTriggerTypeAndIsEnabledTrue(UUID projectId, RuleTriggerType triggerType);
}
