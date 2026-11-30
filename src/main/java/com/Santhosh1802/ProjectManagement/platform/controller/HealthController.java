package com.Santhosh1802.ProjectManagement.platform.controller;

import com.Santhosh1802.ProjectManagement.platform.kafka.KafkaPipelineStatusService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final KafkaPipelineStatusService kafkaPipelineStatusService;

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    public HealthController(KafkaPipelineStatusService kafkaPipelineStatusService) {
        this.kafkaPipelineStatusService = kafkaPipelineStatusService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "timestamp", Instant.now().toString(),
                "kafkaEnabled", kafkaPipelineStatusService.getSnapshot().enabled(),
                "redisEnabled", redisEnabled
        ));
    }
}
