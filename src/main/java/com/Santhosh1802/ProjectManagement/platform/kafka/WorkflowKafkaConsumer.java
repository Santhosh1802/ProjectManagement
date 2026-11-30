package com.Santhosh1802.ProjectManagement.platform.kafka;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskCreatedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskStatusChangedEvent;
import com.Santhosh1802.ProjectManagement.tasks.event.TaskUpdatedEvent;
import com.Santhosh1802.ProjectManagement.workflow.service.WorkflowEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class WorkflowKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(WorkflowKafkaConsumer.class);

    private final DomainEventDeserializer deserializer;
    private final WorkflowEventListener workflowEventListener;

    public WorkflowKafkaConsumer(DomainEventDeserializer deserializer, WorkflowEventListener workflowEventListener) {
        this.deserializer = deserializer;
        this.workflowEventListener = workflowEventListener;
    }

    @KafkaListener(
            topics = "${app.kafka.topic.domain-events:pm.domain.events}",
            groupId = "pm-workflow-group"
    )
    public void consume(String message) {
        try {
            DomainEvent event = deserializer.deserialize(message);
            switch (event) {
                case TaskCreatedEvent e -> workflowEventListener.onTaskCreated(e);
                case TaskUpdatedEvent e -> workflowEventListener.onTaskUpdated(e);
                case TaskStatusChangedEvent e -> workflowEventListener.onTaskStatusChanged(e);
                case null, default -> {
                }
            }
        } catch (Exception e) {
            log.error("[Kafka Workflow Consumer] Error processing event: {}", e.getMessage());
        }
    }
}
