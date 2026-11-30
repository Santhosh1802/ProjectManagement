package com.Santhosh1802.ProjectManagement.platform.kafka;

import com.Santhosh1802.ProjectManagement.comment.event.CommentMentionedEvent;
import com.Santhosh1802.ProjectManagement.comment.event.TaskCommentCreatedEvent;
import com.Santhosh1802.ProjectManagement.notification.service.NotificationService;
import com.Santhosh1802.ProjectManagement.projects.event.ProjectMemberAddedEvent;
import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskCoAssigneesAddedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskCreatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskStatusChangedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskSubtaskToggledEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class NotificationKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationKafkaConsumer.class);

    private final DomainEventDeserializer deserializer;
    private final NotificationService notificationService;

    public NotificationKafkaConsumer(DomainEventDeserializer deserializer, NotificationService notificationService) {
        this.deserializer = deserializer;
        this.notificationService = notificationService;
    }

    @KafkaListener(
            topics = "${app.kafka.topic.domain-events:pm.domain.events}",
            groupId = "pm-notification-group"
    )
    public void consume(String message) {
        try {
            DomainEvent event = deserializer.deserialize(message);
            switch (event) {
                case TaskCreatedEvent e -> notificationService.onTaskCreated(e);
                case TaskStatusChangedEvent e -> notificationService.onTaskStatusChanged(e);
                case TaskCommentCreatedEvent e -> notificationService.onTaskCommentCreated(e);
                case CommentMentionedEvent e -> notificationService.onCommentMentioned(e);
                case ProjectMemberAddedEvent e -> notificationService.onProjectMemberAdded(e);
                case TaskSubtaskToggledEvent e -> notificationService.onTaskSubtaskToggled(e);
                case TaskCoAssigneesAddedEvent e -> notificationService.onTaskCoAssigneesAdded(e);
                case null, default -> {
                }
            }
        } catch (Exception e) {
            log.error("[Kafka Notification Consumer] Error processing event: {}", e.getMessage());
        }
    }
}
