package com.Santhosh1802.ProjectManagement.platform.kafka;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Tracks runtime telemetry and configuration status for the Apache Kafka event pipeline.
 */
@Service
public class KafkaPipelineStatusService {

    @Value("${app.kafka.enabled:false}")
    private boolean enabled;

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    @Value("${app.kafka.topic.domain-events:pm.domain.events}")
    private String domainEventsTopic;

    @Value("${app.kafka.topic.dlq:pm.domain.events.dlq}")
    private String dlqTopic;

    private final AtomicLong publishedCount = new AtomicLong(0);
    private final AtomicLong consumedCount = new AtomicLong(0);
    private final AtomicLong failedCount = new AtomicLong(0);
    private final AtomicReference<Instant> lastPublishedAt = new AtomicReference<>();
    private final AtomicReference<Instant> lastConsumedAt = new AtomicReference<>();
    private final AtomicReference<String> lastError = new AtomicReference<>();

    public void recordPublished() {
        publishedCount.incrementAndGet();
        lastPublishedAt.set(Instant.now());
    }

    public void recordConsumed() {
        consumedCount.incrementAndGet();
        lastConsumedAt.set(Instant.now());
    }

    public void recordFailure(String errorMessage) {
        failedCount.incrementAndGet();
        lastError.set(errorMessage);
    }

    public KafkaStatusSnapshot getSnapshot() {
        return new KafkaStatusSnapshot(
                enabled,
                bootstrapServers,
                domainEventsTopic,
                dlqTopic,
                publishedCount.get(),
                consumedCount.get(),
                failedCount.get(),
                lastPublishedAt.get(),
                lastConsumedAt.get(),
                lastError.get()
        );
    }

    public record KafkaStatusSnapshot(
            boolean enabled,
            String bootstrapServers,
            String domainEventsTopic,
            String dlqTopic,
            long publishedCount,
            long consumedCount,
            long failedCount,
            Instant lastPublishedAt,
            Instant lastConsumedAt,
            String lastError
    ) {
    }
}
