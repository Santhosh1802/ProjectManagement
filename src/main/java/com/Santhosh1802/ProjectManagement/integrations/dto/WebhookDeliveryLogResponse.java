package com.Santhosh1802.ProjectManagement.integrations.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebhookDeliveryLogResponse {
    private UUID id;
    private UUID webhookId;
    private String eventType;
    private String status;
    private Integer httpStatus;
    private String responseSnippet;
    private Integer latencyMs;
    private Instant deliveredAt;
}
