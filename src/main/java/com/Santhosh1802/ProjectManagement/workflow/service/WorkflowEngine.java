package com.Santhosh1802.ProjectManagement.workflow.service;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.notification.entity.Notification;
import com.Santhosh1802.ProjectManagement.notification.entity.NotificationType;
import com.Santhosh1802.ProjectManagement.notification.dto.response.NotificationResponse;
import com.Santhosh1802.ProjectManagement.notification.repository.NotificationRepository;
import com.Santhosh1802.ProjectManagement.platform.realtime.service.RealtimePushService;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskPriority;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import com.Santhosh1802.ProjectManagement.workflow.column.entity.ProjectWorkflowColumn;
import com.Santhosh1802.ProjectManagement.workflow.column.repository.ProjectWorkflowColumnRepository;
import com.Santhosh1802.ProjectManagement.workflow.entity.ExecutionStatus;
import com.Santhosh1802.ProjectManagement.workflow.entity.RuleTriggerType;
import com.Santhosh1802.ProjectManagement.workflow.entity.WorkflowExecutionLog;
import com.Santhosh1802.ProjectManagement.workflow.entity.WorkflowRule;
import com.Santhosh1802.ProjectManagement.workflow.repository.WorkflowExecutionLogRepository;
import com.Santhosh1802.ProjectManagement.workflow.repository.WorkflowRuleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class WorkflowEngine {

    private static final Logger log = LoggerFactory.getLogger(WorkflowEngine.class);

    private final WorkflowRuleRepository workflowRuleRepository;
    private final WorkflowExecutionLogRepository executionLogRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TaskDependencyService taskDependencyService;
    private final NotificationRepository notificationRepository;
    private final RealtimePushService realtimePushService;
    private final ObjectMapper objectMapper;
    private final ProjectWorkflowColumnRepository workflowColumnRepository;

    public WorkflowEngine(
            WorkflowRuleRepository workflowRuleRepository,
            WorkflowExecutionLogRepository executionLogRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectMemberRepository projectMemberRepository,
            TaskDependencyService taskDependencyService,
            NotificationRepository notificationRepository,
            RealtimePushService realtimePushService,
            ObjectMapper objectMapper
    ) {
        this(
                workflowRuleRepository,
                executionLogRepository,
                taskRepository,
                userRepository,
                projectMemberRepository,
                taskDependencyService,
                notificationRepository,
                realtimePushService,
                objectMapper,
                null
        );
    }

    @Autowired
    public WorkflowEngine(
            WorkflowRuleRepository workflowRuleRepository,
            WorkflowExecutionLogRepository executionLogRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectMemberRepository projectMemberRepository,
            TaskDependencyService taskDependencyService,
            NotificationRepository notificationRepository,
            RealtimePushService realtimePushService,
            ObjectMapper objectMapper,
            @Autowired(required = false) ProjectWorkflowColumnRepository workflowColumnRepository
    ) {
        this.workflowRuleRepository = workflowRuleRepository;
        this.executionLogRepository = executionLogRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.taskDependencyService = taskDependencyService;
        this.notificationRepository = notificationRepository;
        this.realtimePushService = realtimePushService;
        this.objectMapper = objectMapper;
        this.workflowColumnRepository = workflowColumnRepository;
    }

    /**
     * Executes matching rules for a trigger event in an isolated new transaction.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processTrigger(RuleTriggerType triggerType, UUID projectId, UUID taskId) {
        if (projectId == null || taskId == null) {
            return;
        }

        List<WorkflowRule> rules = workflowRuleRepository
                .findByProjectIdAndTriggerTypeAndIsEnabledTrue(projectId, triggerType);

        if (rules.isEmpty()) {
            return;
        }

        Task task = taskRepository.findById(taskId).orElse(null);
        if (task == null) {
            log.warn("Workflow engine could not find task {}", taskId);
            return;
        }

        for (WorkflowRule rule : rules) {
            executeRule(rule, task, triggerType);
        }
    }

    private void executeRule(WorkflowRule rule, Task task, RuleTriggerType triggerType) {
        if (!WorkflowExecutionContext.canExecute(rule.getId())) {
            log.info("Skipping rule '{}' ({}) due to loop prevention / execution depth limit",
                    rule.getName(), rule.getId());
            recordExecution(rule, task, triggerType, ExecutionStatus.SKIPPED, "[]", "Execution depth limit reached or rule already executed in current cycle");
            return;
        }

        WorkflowExecutionContext.enter(rule.getId());
        try {
            boolean matches = evaluateConditions(rule.getConditionsJson(), task);
            if (!matches) {
                recordExecution(rule, task, triggerType, ExecutionStatus.SKIPPED, "[]", "Conditions did not match current task state");
                return;
            }

            List<String> executedActions = applyActions(rule.getActionsJson(), task);

            taskRepository.save(task);

            rule.setLastTriggeredAt(Instant.now());
            workflowRuleRepository.save(rule);

            String executedJson = objectMapper.writeValueAsString(executedActions);
            recordExecution(rule, task, triggerType, ExecutionStatus.SUCCESS, executedJson, null);
        } catch (Exception e) {
            log.error("Failed executing workflow rule '{}' ({}): {}", rule.getName(), rule.getId(), e.getMessage());
            String sanitizedError = sanitizeErrorMessage(e.getMessage());
            recordExecution(rule, task, triggerType, ExecutionStatus.FAILED, "[]", sanitizedError);
        } finally {
            WorkflowExecutionContext.exit();
        }
    }

    public boolean evaluateConditions(String conditionsJson, Task task) {
        if (conditionsJson == null || conditionsJson.isBlank() || "[]".equals(conditionsJson.trim())) {
            return true;
        }

        try {
            List<Map<String, Object>> conditions = objectMapper.readValue(
                    conditionsJson,
                    new TypeReference<List<Map<String, Object>>>() {}
            );

            for (Map<String, Object> cond : conditions) {
                String field = String.valueOf(cond.get("field")).toLowerCase();
                String operator = String.valueOf(cond.get("operator")).toUpperCase();
                Object rawValue = cond.get("value");
                String value = rawValue != null ? String.valueOf(rawValue) : null;

                boolean conditionMatched = evaluateSingleCondition(field, operator, value, task);
                if (!conditionMatched) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            log.warn("Failed parsing conditions JSON: {}", conditionsJson, e);
            return false;
        }
    }

    private boolean evaluateSingleCondition(String field, String operator, String value, Task task) {
        switch (field) {
            case "status":
                if ("EQUALS".equals(operator)) {
                    return task.getTaskStatus() != null && task.getTaskStatus().name().equalsIgnoreCase(value);
                } else if ("NOT_EQUALS".equals(operator)) {
                    return task.getTaskStatus() == null || !task.getTaskStatus().name().equalsIgnoreCase(value);
                }
                break;
            case "column": {
                UUID taskColumnId = null;
                try {
                    if (task.getWorkflowColumn() != null) {
                        taskColumnId = task.getWorkflowColumn().getId();
                    }
                } catch (Exception ignored) {
                    taskColumnId = null;
                }
                if ("EQUALS".equals(operator)) {
                    return taskColumnId != null && value != null && taskColumnId.toString().equalsIgnoreCase(value.trim());
                } else if ("NOT_EQUALS".equals(operator)) {
                    return taskColumnId == null || value == null || !taskColumnId.toString().equalsIgnoreCase(value.trim());
                }
                break;
            }
            case "priority":
                if ("EQUALS".equals(operator)) {
                    return task.getTaskPriority() != null && task.getTaskPriority().name().equalsIgnoreCase(value);
                } else if ("NOT_EQUALS".equals(operator)) {
                    return task.getTaskPriority() == null || !task.getTaskPriority().name().equalsIgnoreCase(value);
                }
                break;
            case "assignee":
                if ("IS_UNASSIGNED".equals(operator)) {
                    return task.getAssignedTo() == null;
                } else if ("IS_ASSIGNED".equals(operator)) {
                    return task.getAssignedTo() != null;
                } else if ("EQUALS".equals(operator)) {
                    return task.getAssignedTo() != null && task.getAssignedTo().getId().toString().equalsIgnoreCase(value);
                }
                break;
            default:
                log.debug("Unknown condition field: {}", field);
                return false;
        }
        return false;
    }

    public List<String> applyActions(String actionsJson, Task task) throws Exception {
        if (actionsJson == null || actionsJson.isBlank()) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> actions = objectMapper.readValue(
                actionsJson,
                new TypeReference<List<Map<String, Object>>>() {}
        );

        List<String> executed = new ArrayList<>();

        for (Map<String, Object> action : actions) {
            String type = String.valueOf(action.get("type")).toUpperCase();
            @SuppressWarnings("unchecked")
            Map<String, Object> params = (Map<String, Object>) action.getOrDefault("parameters", Collections.emptyMap());

            switch (type) {
                case "CHANGE_STATUS": {
                    String statusStr = String.valueOf(params.get("status"));
                    TaskStatus targetStatus = TaskStatus.valueOf(statusStr.toUpperCase());
                    if (taskDependencyService != null) {
                        taskDependencyService.validateTaskStatusTransition(task.getId(), targetStatus);
                    }
                    task.setTaskStatus(targetStatus);
                    if (workflowColumnRepository != null && task.getProject() != null && task.getProject().getId() != null) {
                        boolean sameCategory = false;
                        try {
                            if (task.getWorkflowColumn() != null && !task.getWorkflowColumn().isArchived()) {
                                sameCategory = task.getWorkflowColumn().getStatusCategory() == targetStatus;
                            }
                        } catch (Exception ignored) {
                            sameCategory = false;
                        }
                        if (!sameCategory) {
                            ProjectWorkflowColumn matchedCol = workflowColumnRepository
                                    .findFirstByProjectIdAndStatusCategoryAndArchivedFalseOrderBySortOrderAscCreatedAtAsc(
                                            task.getProject().getId(),
                                            targetStatus
                                    )
                                    .orElse(null);
                            if (matchedCol != null) {
                                task.setWorkflowColumn(matchedCol);
                            }
                        }
                    }
                    executed.add("Changed status to " + targetStatus);
                    break;
                }
                case "MOVE_TO_COLUMN": {
                    String colIdStr = String.valueOf(params.get("columnId"));
                    UUID columnId = UUID.fromString(colIdStr.trim());
                    if (workflowColumnRepository == null || task.getProject() == null) {
                        throw new IllegalStateException("Workflow column repository unavailable");
                    }
                    ProjectWorkflowColumn targetCol = workflowColumnRepository
                            .findByIdAndProjectId(columnId, task.getProject().getId())
                            .orElseThrow(() -> new IllegalArgumentException(
                                    "Target workflow column not found in project: " + columnId
                            ));
                    if (targetCol.isArchived()) {
                        throw new IllegalArgumentException(
                                "Target workflow column '" + targetCol.getName() + "' is archived"
                        );
                    }
                    if (taskDependencyService != null) {
                        taskDependencyService.validateTaskStatusTransition(task.getId(), targetCol.getStatusCategory());
                    }
                    if (targetCol.isEnforceWipLimit() && targetCol.getWipLimit() != null && targetCol.getWipLimit() > 0) {
                        boolean alreadyInCol = false;
                        try {
                            alreadyInCol = task.getWorkflowColumn() != null
                                    && targetCol.getId().equals(task.getWorkflowColumn().getId());
                        } catch (Exception ignored) {
                            alreadyInCol = false;
                        }
                        if (!alreadyInCol) {
                            long currentInCol = taskRepository.countByWorkflowColumnId(targetCol.getId());
                            if (currentInCol >= targetCol.getWipLimit()) {
                                throw new IllegalArgumentException(
                                        "Column '" + targetCol.getName() + "' has reached its strict WIP limit of "
                                                + targetCol.getWipLimit()
                                );
                            }
                        }
                    }
                    task.setWorkflowColumn(targetCol);
                    task.setTaskStatus(targetCol.getStatusCategory());
                    executed.add("Moved to column '" + targetCol.getName() + "' (" + targetCol.getStatusCategory() + ")");
                    break;
                }
                case "CHANGE_PRIORITY": {
                    String priorityStr = String.valueOf(params.get("priority"));
                    TaskPriority targetPriority = TaskPriority.valueOf(priorityStr.toUpperCase());
                    task.setTaskPriority(targetPriority);
                    executed.add("Changed priority to " + targetPriority);
                    break;
                }
                case "ASSIGN_TO_USER": {
                    String userIdStr = String.valueOf(params.get("userId"));
                    UUID userId = UUID.fromString(userIdStr);
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new UserNotFoundException("Assignee user not found: " + userId));

                    // Verify user is an active member or owner of the project
                    Project project = task.getProject();
                    boolean isOwner = project.getOwner() != null && project.getOwner().getId().equals(user.getId());
                    boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), user.getId());

                    if (!isOwner && !isMember) {
                        throw new IllegalArgumentException("User " + user.getEmail() + " is not a member of project " + project.getName());
                    }

                    task.setAssignedTo(user);
                    executed.add("Assigned to " + user.getFirstName() + " " + user.getLastName());
                    break;
                }
                case "SEND_NOTIFICATION": {
                    String message = String.valueOf(params.getOrDefault("message", "Task automated update notification"));
                    User recipient = task.getAssignedTo();
                    if (recipient == null && task.getProject() != null) {
                        recipient = task.getProject().getOwner();
                    }
                    if (recipient != null) {
                        Notification notification = Notification.builder()
                                .recipient(recipient)
                                .type(NotificationType.TASK_STATUS_CHANGED)
                                .title("Workflow Automation")
                                .message(message)
                                .taskId(task.getId())
                                .projectId(task.getProject() != null ? task.getProject().getId() : null)
                                .isRead(false)
                                .build();
                        Notification saved = notificationRepository.save(notification);
                        NotificationResponse notifRes = new NotificationResponse(
                                saved.getId(),
                                recipient.getId(),
                                saved.getType(),
                                saved.getTitle(),
                                saved.getMessage(),
                                saved.getTaskId(),
                                saved.getProjectId(),
                                null,
                                false,
                                saved.getCreatedAt()
                        );
                        realtimePushService.sendNotificationToUser(recipient.getEmail(), notifRes);
                        executed.add("Sent notification to " + recipient.getEmail());
                    }
                    break;
                }
                default:
                    log.warn("Unsupported rule action type: {}", type);
            }
        }
        return executed;
    }

    private void recordExecution(
            WorkflowRule rule,
            Task task,
            RuleTriggerType triggerType,
            ExecutionStatus status,
            String actionsJson,
            String errorMessage
    ) {
        WorkflowExecutionLog logEntry = WorkflowExecutionLog.builder()
                .rule(rule)
                .ruleName(rule.getName())
                .projectId(rule.getProject().getId())
                .taskId(task != null ? task.getId() : rule.getProject().getId())
                .triggerType(triggerType)
                .status(status)
                .actionsExecutedJson(actionsJson)
                .errorMessage(errorMessage)
                .build();
        executionLogRepository.save(logEntry);
    }

    private String sanitizeErrorMessage(String rawMessage) {
        if (rawMessage == null) {
            return "Unknown workflow rule execution failure";
        }
        if (rawMessage.length() > 950) {
            return rawMessage.substring(0, 950) + "...";
        }
        return rawMessage;
    }
}
