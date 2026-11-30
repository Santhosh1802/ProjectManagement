package com.Santhosh1802.ProjectManagement.platform.kafka;

import com.Santhosh1802.ProjectManagement.platform.realtime.service.RealtimePushService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Consumes domain events from Apache Kafka and forwards them to real-time WebSocket subscribers.
 * Failed messages are routed to the configured Dead Letter Queue (DLQ) topic.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaDomainEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaDomainEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final RealtimePushService realtimePushService;
    private final KafkaPipelineStatusService statusService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.kafka.topic.dlq:pm.domain.events.dlq}")
    private String dlqTopic;

    public KafkaDomainEventConsumer(
            ObjectMapper objectMapper,
            RealtimePushService realtimePushService,
            KafkaPipelineStatusService statusService,
            KafkaTemplate<String, String> kafkaTemplate
    ) {
        this.objectMapper = objectMapper;
        this.realtimePushService = realtimePushService;
        this.statusService = statusService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(
            topics = "${app.kafka.topic.domain-events:pm.domain.events}",
            groupId = "${spring.kafka.consumer.group-id:project-management-group}"
    )
    public void consume(String message) {
        try {
            DomainEventEnvelope envelope = objectMapper.readValue(message, DomainEventEnvelope.class);
            realtimePushService.broadcastDomainEvent(envelope);
            statusService.recordConsumed();
            log.debug("[Kafka Consumer] Processed domain event {} ({})", envelope.eventType(), envelope.eventId());
        } catch (Exception e) {
            log.error("[Kafka Consumer] Failed to process message, routing to DLQ {}: {}", dlqTopic, e.getMessage());
            statusService.recordFailure(e.getMessage());
            try {
                kafkaTemplate.send(dlqTopic, message);
            } catch (Exception dlqEx) {
                log.error("[Kafka Consumer] Failed to route message to DLQ: {}", dlqEx.getMessage());
            }
        }
    }
}
