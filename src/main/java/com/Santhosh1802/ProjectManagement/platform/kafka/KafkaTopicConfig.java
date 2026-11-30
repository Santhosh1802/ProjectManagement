package com.Santhosh1802.ProjectManagement.platform.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaTopicConfig {

    @Value("${app.kafka.topic.domain-events:pm.domain.events}")
    private String domainEventsTopic;

    @Value("${app.kafka.topic.dlq:pm.domain.events.dlq}")
    private String dlqTopic;

    @Bean
    public NewTopic domainEventsTopic() {
        return TopicBuilder.name(domainEventsTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic domainEventsDlqTopic() {
        return TopicBuilder.name(dlqTopic)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
