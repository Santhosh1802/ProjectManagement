package com.Santhosh1802.ProjectManagement.platform.kafka;

import com.Santhosh1802.ProjectManagement.audit.service.ActivityLogService;
import com.Santhosh1802.ProjectManagement.comment.event.TaskCommentCreatedEvent;
import com.Santhosh1802.ProjectManagement.projects.event.ProjectCreatedEvent;
import com.Santhosh1802.ProjectManagement.projects.event.ProjectMemberAddedEvent;
import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class AuditKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(AuditKafkaConsumer.class);

    private final DomainEventDeserializer deserializer;
    private final ActivityLogService activityLogService;

    public AuditKafkaConsumer(DomainEventDeserializer deserializer, ActivityLogService activityLogService) {
        this.deserializer = deserializer;
        this.activityLogService = activityLogService;
    }

    @KafkaListener(
            topics = "${app.kafka.topic.domain-events:pm.domain.events}",
            groupId = "pm-audit-group"
    )
    public void consume(String message) {
        try {
            DomainEvent event = deserializer.deserialize(message);
            switch (event) {
                case TaskCreatedEvent e -> activityLogService.onTaskCreated(e);
                case TaskUpdatedEvent e -> activityLogService.onTaskUpdated(e);
                case TaskStatusChangedEvent e -> activityLogService.onTaskStatusChanged(e);
                case ProjectCreatedEvent e -> activityLogService.onProjectCreated(e);
                case ProjectMemberAddedEvent e -> activityLogService.onProjectMemberAdded(e);
                case TaskCommentCreatedEvent e -> activityLogService.onTaskCommentCreated(e);
                case TaskDependencyCreatedEvent e -> activityLogService.onTaskDependencyCreated(e);
                case TaskDependencyRemovedEvent e -> activityLogService.onTaskDependencyRemoved(e);
                case TaskSubtaskToggledEvent e -> activityLogService.onTaskSubtaskToggled(e);
                case TaskCoAssigneesAddedEvent e -> activityLogService.onTaskCoAssigneesAdded(e);
                case TimeLoggedEvent e -> activityLogService.onTimeLogged(e);
                case ProjectExpenseLoggedEvent e -> activityLogService.onProjectExpenseLogged(e);
                case ProjectBudgetUpdatedEvent e -> activityLogService.onProjectBudgetUpdated(e);
                case null, default -> {
                }
            }
        } catch (Exception e) {
            log.error("[Kafka Audit Consumer] Error processing event: {}", e.getMessage());
        }
    }
}
