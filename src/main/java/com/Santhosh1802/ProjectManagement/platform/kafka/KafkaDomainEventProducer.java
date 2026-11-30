package com.Santhosh1802.ProjectManagement.platform.kafka;

import com.Santhosh1802.ProjectManagement.platform.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

/**
 * Bridges committed Spring DomainEvents to Apache Kafka for durable, distributed event streaming.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaDomainEventProducer {

    private static final Logger log = LoggerFactory.getLogger(KafkaDomainEventProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final KafkaPipelineStatusService statusService;

    @Value("${app.kafka.topic.domain-events:pm.domain.events}")
    private String domainEventsTopic;

    public KafkaDomainEventProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            KafkaPipelineStatusService statusService
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.statusService = statusService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDomainEvent(DomainEvent event) {
        if (event == null) {
            return;
        }
        try {
            String eventType = toEventType(event.getClass().getSimpleName());
            String key = event.eventId() != null ? event.eventId().toString() : eventType;
            DomainEventEnvelope envelope = new DomainEventEnvelope(
                    event.eventId(),
                    eventType,
                    event.occurredAt(),
                    key,
                    event
            );
            String payloadJson = objectMapper.writeValueAsString(envelope);

            kafkaTemplate.send(domainEventsTopic, key, payloadJson)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("[Kafka Producer] Failed to publish {} ({}): {}", eventType, key, ex.getMessage());
                            statusService.recordFailure(ex.getMessage());
                        } else {
                            log.debug("[Kafka Producer] Published {} ({}) to topic {}", eventType, key, domainEventsTopic);
                            statusService.recordPublished();
                        }
                    });
        } catch (Exception e) {
            log.error("[Kafka Producer] Error serializing domain event {}: {}", event.getClass().getSimpleName(), e.getMessage());
            statusService.recordFailure(e.getMessage());
        }
    }

    private String toEventType(String className) {
        // e.g. TaskStatusChangedEvent -> TASK_STATUS_CHANGED
        String stripped = className.endsWith("Event")
                ? className.substring(0, className.length() - "Event".length())
                : className;
        return stripped.replaceAll("([a-z])([A-Z]+)", "$1_$2").toUpperCase();
    }
}
