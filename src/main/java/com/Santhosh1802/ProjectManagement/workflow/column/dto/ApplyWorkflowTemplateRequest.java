package com.Santhosh1802.ProjectManagement.workflow.column.dto;

import com.Santhosh1802.ProjectManagement.workflow.column.entity.WorkflowTemplateType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApplyWorkflowTemplateRequest {

    @NotNull(message = "template is required")
    private WorkflowTemplateType template;
}
