package com.Santhosh1802.ProjectManagement.platform.kafka;

import com.Santhosh1802.ProjectManagement.attachment.event.TaskAttachmentAddedEvent;
import com.Santhosh1802.ProjectManagement.comment.event.CommentMentionedEvent;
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
import com.Santhosh1802.ProjectManagement.whiteboard.event.WhiteboardUpdatedEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class DomainEventDeserializer {

    private static final Map<String, Class<? extends DomainEvent>> EVENT_TYPES = Map.ofEntries(
            Map.entry("TASK_CREATED", TaskCreatedEvent.class),
            Map.entry("TASK_UPDATED", TaskUpdatedEvent.class),
            Map.entry("TASK_STATUS_CHANGED", TaskStatusChangedEvent.class),
            Map.entry("PROJECT_CREATED", ProjectCreatedEvent.class),
            Map.entry("PROJECT_MEMBER_ADDED", ProjectMemberAddedEvent.class),
            Map.entry("TASK_COMMENT_CREATED", TaskCommentCreatedEvent.class),
            Map.entry("COMMENT_MENTIONED", CommentMentionedEvent.class),
            Map.entry("TASK_DEPENDENCY_CREATED", TaskDependencyCreatedEvent.class),
            Map.entry("TASK_DEPENDENCY_REMOVED", TaskDependencyRemovedEvent.class),
            Map.entry("TASK_ATTACHMENT_ADDED", TaskAttachmentAddedEvent.class),
            Map.entry("WHITEBOARD_UPDATED", WhiteboardUpdatedEvent.class),
            Map.entry("TASK_SUBTASK_TOGGLED", TaskSubtaskToggledEvent.class),
            Map.entry("TASK_CO_ASSIGNEES_ADDED", TaskCoAssigneesAddedEvent.class),
            Map.entry("TIME_LOGGED", TimeLoggedEvent.class),
            Map.entry("PROJECT_EXPENSE_LOGGED", ProjectExpenseLoggedEvent.class),
            Map.entry("PROJECT_BUDGET_UPDATED", ProjectBudgetUpdatedEvent.class)
    );

    private final ObjectMapper objectMapper;

    public DomainEventDeserializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public DomainEvent deserialize(String jsonMessage) {
        DomainEventEnvelope envelope = objectMapper.readValue(jsonMessage, DomainEventEnvelope.class);
        if (envelope == null || envelope.eventType() == null) {
            return null;
        }
        Class<? extends DomainEvent> targetClass = EVENT_TYPES.get(envelope.eventType());
        if (targetClass == null || envelope.payload() == null) {
            return null;
        }
        return objectMapper.convertValue(envelope.payload(), targetClass);
    }
}
