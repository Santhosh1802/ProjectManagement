package com.Santhosh1802.ProjectManagement.workflow.dto;

import com.Santhosh1802.ProjectManagement.workflow.entity.RuleTriggerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateWorkflowRuleRequest {

    @NotBlank(message = "Rule name is required")
    @Size(max = 150, message = "Rule name must not exceed 150 characters")
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotNull(message = "Trigger type is required")
    private RuleTriggerType triggerType;

    @NotBlank(message = "Conditions JSON is required")
    private String conditionsJson;

    @NotBlank(message = "Actions JSON is required")
    private String actionsJson;

    private Boolean isEnabled;
}
