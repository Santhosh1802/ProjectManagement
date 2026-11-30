package com.Santhosh1802.ProjectManagement.workflow.service;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.workflow.column.entity.ProjectWorkflowColumn;
import com.Santhosh1802.ProjectManagement.workflow.column.repository.ProjectWorkflowColumnRepository;
import com.Santhosh1802.ProjectManagement.workflow.dto.CreateWorkflowRuleRequest;
import com.Santhosh1802.ProjectManagement.workflow.dto.UpdateWorkflowRuleRequest;
import com.Santhosh1802.ProjectManagement.workflow.dto.WorkflowExecutionLogResponse;
import com.Santhosh1802.ProjectManagement.workflow.dto.WorkflowRuleResponse;
import com.Santhosh1802.ProjectManagement.workflow.entity.WorkflowExecutionLog;
import com.Santhosh1802.ProjectManagement.workflow.entity.WorkflowRule;
import com.Santhosh1802.ProjectManagement.workflow.repository.WorkflowExecutionLogRepository;
import com.Santhosh1802.ProjectManagement.workflow.repository.WorkflowRuleRepository;
import com.Santhosh1802.ProjectManagement.workspace.entity.PlanTier;
import com.Santhosh1802.ProjectManagement.workspace.exception.QuotaExceededException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional
public class WorkflowRuleService {

    private static final Set<String> ALLOWED_CONDITION_FIELDS = Set.of("status", "column", "priority", "assignee");
    private static final Set<String> ALLOWED_CONDITION_OPERATORS = Set.of("EQUALS", "NOT_EQUALS", "IS_UNASSIGNED", "IS_ASSIGNED");
    private static final Set<String> ALLOWED_ACTION_TYPES = Set.of(
            "CHANGE_STATUS",
            "MOVE_TO_COLUMN",
            "CHANGE_PRIORITY",
            "ASSIGN_TO_USER",
            "SEND_NOTIFICATION"
    );

    private final WorkflowRuleRepository ruleRepository;
    private final WorkflowExecutionLogRepository logRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ObjectMapper objectMapper;
    private final ProjectWorkflowColumnRepository workflowColumnRepository;

    public WorkflowRuleService(
            WorkflowRuleRepository ruleRepository,
            WorkflowExecutionLogRepository logRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ProjectMemberRepository projectMemberRepository,
            ObjectMapper objectMapper
    ) {
        this(ruleRepository, logRepository, projectRepository, userRepository, projectMemberRepository, objectMapper, null);
    }

    @Autowired
    public WorkflowRuleService(
            WorkflowRuleRepository ruleRepository,
            WorkflowExecutionLogRepository logRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ProjectMemberRepository projectMemberRepository,
            ObjectMapper objectMapper,
            @Autowired(required = false) ProjectWorkflowColumnRepository workflowColumnRepository
    ) {
        this.ruleRepository = ruleRepository;
        this.logRepository = logRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.objectMapper = objectMapper;
        this.workflowColumnRepository = workflowColumnRepository;
    }

    @Transactional(readOnly = true)
    public List<WorkflowRuleResponse> getRulesByProject(UUID projectId) {
        return ruleRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkflowRuleResponse getRuleById(UUID ruleId) {
        WorkflowRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow rule not found: " + ruleId));
        return toResponse(rule);
    }

    public WorkflowRuleResponse createRule(UUID projectId, CreateWorkflowRuleRequest request, Authentication authentication) {
        User creator = getCurrentUser(authentication);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project not found: " + projectId));

        if (project.getWorkspace() != null) {
            PlanTier plan = project.getWorkspace().getPlanTier() != null
                    ? project.getWorkspace().getPlanTier()
                    : PlanTier.FREE;
            if (!plan.isWorkflowRulesUnlimited()) {
                long existingRules = ruleRepository.findByProjectIdOrderByCreatedAtDesc(projectId).size();
                if (existingRules >= plan.getMaxWorkflowRules()) {
                    throw new QuotaExceededException(
                            "Project workspace has reached the " + plan.name() + " plan limit of " + plan.getMaxWorkflowRules() + " workflow rules."
                    );
                }
            }
        }

        validateConditionsJson(request.getConditionsJson());
        validateActionsJson(request.getActionsJson(), project);

        WorkflowRule rule = WorkflowRule.builder()
                .name(request.getName().trim())
                .description(request.getDescription())
                .project(project)
                .triggerType(request.getTriggerType())
                .conditionsJson(request.getConditionsJson())
                .actionsJson(request.getActionsJson())
                .isEnabled(request.isEnabled())
                .createdBy(creator)
                .build();

        WorkflowRule saved = ruleRepository.save(rule);
        return toResponse(saved);
    }

    public WorkflowRuleResponse updateRule(UUID ruleId, UpdateWorkflowRuleRequest request, Authentication authentication) {
        WorkflowRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow rule not found: " + ruleId));

        validateConditionsJson(request.getConditionsJson());
        validateActionsJson(request.getActionsJson(), rule.getProject());

        rule.setName(request.getName().trim());
        rule.setDescription(request.getDescription());
        rule.setTriggerType(request.getTriggerType());
        rule.setConditionsJson(request.getConditionsJson());
        rule.setActionsJson(request.getActionsJson());
        if (request.getIsEnabled() != null) {
            rule.setEnabled(request.getIsEnabled());
        }

        WorkflowRule updated = ruleRepository.save(rule);
        return toResponse(updated);
    }

    public WorkflowRuleResponse toggleRule(UUID ruleId) {
        WorkflowRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow rule not found: " + ruleId));

        rule.setEnabled(!rule.isEnabled());
        WorkflowRule updated = ruleRepository.save(rule);
        return toResponse(updated);
    }

    public void deleteRule(UUID ruleId) {
        WorkflowRule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow rule not found: " + ruleId));
        ruleRepository.delete(rule);
    }

    @Transactional(readOnly = true)
    public List<WorkflowExecutionLogResponse> getRecentExecutions(UUID ruleId) {
        return logRepository.findTop20ByRuleIdOrderByExecutedAtDesc(ruleId)
                .stream()
                .map(this::toLogResponse)
                .toList();
    }

    private void validateConditionsJson(String json) {
        if (json == null || json.isBlank() || "[]".equals(json.trim())) {
            return;
        }
        try {
            List<Map<String, Object>> conditions = objectMapper.readValue(
                    json,
                    new TypeReference<List<Map<String, Object>>>() {}
            );
            for (Map<String, Object> cond : conditions) {
                String field = String.valueOf(cond.get("field")).toLowerCase();
                String operator = String.valueOf(cond.get("operator")).toUpperCase();
                if (!ALLOWED_CONDITION_FIELDS.contains(field)) {
                    throw new IllegalArgumentException("Invalid condition field: " + field);
                }
                if (!ALLOWED_CONDITION_OPERATORS.contains(operator)) {
                    throw new IllegalArgumentException("Invalid condition operator: " + operator);
                }
                if ("column".equals(field)) {
                    Object rawVal = cond.get("value");
                    if (rawVal == null || String.valueOf(rawVal).isBlank()) {
                        throw new IllegalArgumentException("Column condition requires a valid column ID");
                    }
                    try {
                        UUID.fromString(String.valueOf(rawVal).trim());
                    } catch (IllegalArgumentException ex) {
                        throw new IllegalArgumentException("Invalid workflow column ID in condition: " + rawVal);
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Malformed conditions JSON format: " + e.getMessage());
        }
    }

    private void validateActionsJson(String json, Project project) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Actions list cannot be empty");
        }
        try {
            List<Map<String, Object>> actions = objectMapper.readValue(
                    json,
                    new TypeReference<List<Map<String, Object>>>() {}
            );
            if (actions.isEmpty()) {
                throw new IllegalArgumentException("At least one action is required");
            }
            for (Map<String, Object> action : actions) {
                String type = String.valueOf(action.get("type")).toUpperCase();
                if (!ALLOWED_ACTION_TYPES.contains(type)) {
                    throw new IllegalArgumentException("Invalid action type: " + type);
                }

                @SuppressWarnings("unchecked")
                Map<String, Object> params = (Map<String, Object>) action.getOrDefault("parameters", Collections.emptyMap());

                if ("ASSIGN_TO_USER".equals(type)) {
                    String userIdStr = String.valueOf(params.get("userId"));
                    UUID userId = UUID.fromString(userIdStr);
                    boolean isOwner = project.getOwner() != null && project.getOwner().getId().equals(userId);
                    boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId);
                    if (!isOwner && !isMember) {
                        throw new IllegalArgumentException("Target assignee is not a member of this project");
                    }
                } else if ("MOVE_TO_COLUMN".equals(type)) {
                    Object rawColId = params.get("columnId");
                    if (rawColId == null || String.valueOf(rawColId).isBlank()) {
                        throw new IllegalArgumentException("MOVE_TO_COLUMN action requires columnId");
                    }
                    UUID columnId = UUID.fromString(String.valueOf(rawColId).trim());
                    if (workflowColumnRepository != null && project != null && project.getId() != null) {
                        ProjectWorkflowColumn col = workflowColumnRepository.findByIdAndProjectId(columnId, project.getId())
                                .orElseThrow(() -> new IllegalArgumentException("Target workflow column does not belong to this project"));
                        if (col.isArchived()) {
                            throw new IllegalArgumentException("Cannot target an archived workflow column in automation rule");
                        }
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Malformed actions JSON format: " + e.getMessage());
        }
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User not authenticated");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("User not found: " + authentication.getName()));
    }

    public WorkflowRuleResponse toResponse(WorkflowRule rule) {
        return WorkflowRuleResponse.builder()
                .id(rule.getId())
                .name(rule.getName())
                .description(rule.getDescription())
                .projectId(rule.getProject() != null ? rule.getProject().getId() : null)
                .projectName(rule.getProject() != null ? rule.getProject().getName() : null)
                .triggerType(rule.getTriggerType())
                .conditionsJson(rule.getConditionsJson())
                .actionsJson(rule.getActionsJson())
                .isEnabled(rule.isEnabled())
                .createdById(rule.getCreatedBy() != null ? rule.getCreatedBy().getId() : null)
                .createdByName(rule.getCreatedBy() != null
                        ? rule.getCreatedBy().getFirstName() + " " + rule.getCreatedBy().getLastName()
                        : null)
                .lastTriggeredAt(rule.getLastTriggeredAt())
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }

    public WorkflowExecutionLogResponse toLogResponse(WorkflowExecutionLog logEntry) {
        return WorkflowExecutionLogResponse.builder()
                .id(logEntry.getId())
                .ruleId(logEntry.getRule() != null ? logEntry.getRule().getId() : null)
                .ruleName(logEntry.getRuleName())
                .projectId(logEntry.getProjectId())
                .taskId(logEntry.getTaskId())
                .triggerType(logEntry.getTriggerType())
                .status(logEntry.getStatus())
                .actionsExecutedJson(logEntry.getActionsExecutedJson())
                .errorMessage(logEntry.getErrorMessage())
                .executedAt(logEntry.getExecutedAt())
                .build();
    }
}
