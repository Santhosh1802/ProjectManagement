package com.Santhosh1802.ProjectManagement.workflow.dto;

import com.Santhosh1802.ProjectManagement.workflow.entity.ExecutionStatus;
import com.Santhosh1802.ProjectManagement.workflow.entity.RuleTriggerType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowExecutionLogResponse {

    private UUID id;
    private UUID ruleId;
    private String ruleName;
    private UUID projectId;
    private UUID taskId;
    private RuleTriggerType triggerType;
    private ExecutionStatus status;
    private String actionsExecutedJson;
    private String errorMessage;
    private Instant executedAt;
}
