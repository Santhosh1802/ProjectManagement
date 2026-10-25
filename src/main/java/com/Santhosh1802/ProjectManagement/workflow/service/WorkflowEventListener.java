package com.Santhosh1802.ProjectManagement.workflow.service;

import com.Santhosh1802.ProjectManagement.tasks.event.TaskCreatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskStatusChangedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskUpdatedEvent;
import com.Santhosh1802.ProjectManagement.workflow.entity.RuleTriggerType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class WorkflowEventListener {

    private static final Logger log = LoggerFactory.getLogger(WorkflowEventListener.class);

    private final WorkflowEngine workflowEngine;

    public WorkflowEventListener(WorkflowEngine workflowEngine) {
        this.workflowEngine = workflowEngine;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskCreated(TaskCreatedEvent event) {
        log.debug("Workflow trigger evaluated for TaskCreatedEvent: {}", event.taskId());
        try {
            workflowEngine.processTrigger(RuleTriggerType.TASK_CREATED, event.projectId(), event.taskId());
        } catch (Exception e) {
            log.error("Error processing workflow trigger for TaskCreatedEvent: {}", e.getMessage());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskStatusChanged(TaskStatusChangedEvent event) {
        log.debug("Workflow trigger evaluated for TaskStatusChangedEvent: {}", event.taskId());
        try {
            workflowEngine.processTrigger(RuleTriggerType.TASK_STATUS_CHANGED, event.projectId(), event.taskId());
        } catch (Exception e) {
            log.error("Error processing workflow trigger for TaskStatusChangedEvent: {}", e.getMessage());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskUpdated(TaskUpdatedEvent event) {
        log.debug("Workflow trigger evaluated for TaskUpdatedEvent: {}", event.taskId());
        try {
            // Task assigned trigger
            if (event.assignedToId() != null) {
                workflowEngine.processTrigger(RuleTriggerType.TASK_ASSIGNED, event.projectId(), event.taskId());
            }
            // Due date changed trigger
            if (event.dueDate() != null) {
                workflowEngine.processTrigger(RuleTriggerType.TASK_DUE_DATE_CHANGED, event.projectId(), event.taskId());
            }
        } catch (Exception e) {
            log.error("Error processing workflow trigger for TaskUpdatedEvent: {}", e.getMessage());
        }
    }
}
