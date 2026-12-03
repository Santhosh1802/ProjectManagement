package com.Santhosh1802.ProjectManagement.gitops.dto;

import java.util.List;
import java.util.UUID;

public record GitWebhookIngestResponse(
        String provider,
        String eventType,
        String repoFullName,
        int matchedTasks,
        int linksUpserted,
        int workflowTriggersFired,
        List<UUID> taskIds
) {}
