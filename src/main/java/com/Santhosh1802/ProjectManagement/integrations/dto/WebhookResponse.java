package com.Santhosh1802.ProjectManagement.integrations.dto;

import com.Santhosh1802.ProjectManagement.integrations.entity.WebhookProvider;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebhookResponse {
    private UUID id;
    private UUID workspaceId;
    private String name;
    private WebhookProvider provider;
    private String targetUrl;
    private String signingSecretPreview;
    private List<String> eventTypes;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
