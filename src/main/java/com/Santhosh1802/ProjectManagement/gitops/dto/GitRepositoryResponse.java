package com.Santhosh1802.ProjectManagement.gitops.dto;

import com.Santhosh1802.ProjectManagement.gitops.entity.GitProvider;

import java.time.Instant;
import java.util.UUID;

public record GitRepositoryResponse(
        UUID id,
        UUID projectId,
        GitProvider provider,
        String repoFullName,
        String repoUrl,
        String defaultBranch,
        boolean isActive,
        String webhookUrl,
        String webhookSecretPreview,
        String plainWebhookSecret,
        Instant createdAt,
        Instant updatedAt
) {}
