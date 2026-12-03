package com.Santhosh1802.ProjectManagement.platform.event;

import com.Santhosh1802.ProjectManagement.audit.service.ActivityLogService;
import com.Santhosh1802.ProjectManagement.comment.event.CommentMentionedEvent;
import com.Santhosh1802.ProjectManagement.comment.event.TaskCommentCreatedEvent;
import com.Santhosh1802.ProjectManagement.notification.service.NotificationService;
import com.Santhosh1802.ProjectManagement.projects.event.ProjectCreatedEvent;
import com.Santhosh1802.ProjectManagement.projects.event.ProjectMemberAddedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskCoAssigneesAddedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskCreatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskDependencyCreatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskDependencyRemovedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskStatusChangedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskSubtaskToggledEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskUpdatedEvent;
import com.Santhosh1802.ProjectManagement.timetracking.event.ProjectBudgetUpdatedEvent;
import com.Santhosh1802.ProjectManagement.timetracking.event.ProjectExpenseLoggedEvent;
import com.Santhosh1802.ProjectManagement.timetracking.event.TimeLoggedEvent;
import com.Santhosh1802.ProjectManagement.workflow.service.WorkflowEventListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Fallback in-process AFTER_COMMIT event bridge used only when Apache Kafka is disabled.
 * When app.kafka.enabled=true, KafkaDomainEventProducer + independent Kafka consumer groups
 * handle all cross-service reactions asynchronously.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class InProcessDomainEventBridge {

    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;
    private final WorkflowEventListener workflowEventListener;

    public InProcessDomainEventBridge(
            ActivityLogService activityLogService,
            NotificationService notificationService,
            WorkflowEventListener workflowEventListener
    ) {
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
        this.workflowEventListener = workflowEventListener;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDomainEvent(DomainEvent event) {
        switch (event) {
            case TaskCreatedEvent e -> {
                activityLogService.onTaskCreated(e);
                notificationService.onTaskCreated(e);
                workflowEventListener.onTaskCreated(e);
            }
            case TaskUpdatedEvent e -> {
                activityLogService.onTaskUpdated(e);
                workflowEventListener.onTaskUpdated(e);
            }
            case TaskStatusChangedEvent e -> {
                activityLogService.onTaskStatusChanged(e);
                notificationService.onTaskStatusChanged(e);
                workflowEventListener.onTaskStatusChanged(e);
            }
            case ProjectCreatedEvent e -> activityLogService.onProjectCreated(e);
            case ProjectMemberAddedEvent e -> {
                activityLogService.onProjectMemberAdded(e);
                notificationService.onProjectMemberAdded(e);
            }
            case TaskCommentCreatedEvent e -> {
                activityLogService.onTaskCommentCreated(e);
                notificationService.onTaskCommentCreated(e);
            }
            case CommentMentionedEvent e -> notificationService.onCommentMentioned(e);
            case TaskDependencyCreatedEvent e -> activityLogService.onTaskDependencyCreated(e);
            case TaskDependencyRemovedEvent e -> activityLogService.onTaskDependencyRemoved(e);
            case TaskSubtaskToggledEvent e -> {
                activityLogService.onTaskSubtaskToggled(e);
                notificationService.onTaskSubtaskToggled(e);
            }
            case TaskCoAssigneesAddedEvent e -> {
                activityLogService.onTaskCoAssigneesAdded(e);
                notificationService.onTaskCoAssigneesAdded(e);
            }
            case TimeLoggedEvent e -> activityLogService.onTimeLogged(e);
            case ProjectExpenseLoggedEvent e -> activityLogService.onProjectExpenseLogged(e);
            case ProjectBudgetUpdatedEvent e -> activityLogService.onProjectBudgetUpdated(e);
            default -> {
            }
        }
    }
}
