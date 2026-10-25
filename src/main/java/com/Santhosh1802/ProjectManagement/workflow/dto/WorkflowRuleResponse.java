package com.Santhosh1802.ProjectManagement.workflow.dto;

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
public class WorkflowRuleResponse {

    private UUID id;
    private String name;
    private String description;
    private UUID projectId;
    private String projectName;
    private RuleTriggerType triggerType;
    private String conditionsJson;
    private String actionsJson;
    private boolean isEnabled;
    private UUID createdById;
    private String createdByName;
    private Instant lastTriggeredAt;
    private Instant createdAt;
    private Instant updatedAt;
}
