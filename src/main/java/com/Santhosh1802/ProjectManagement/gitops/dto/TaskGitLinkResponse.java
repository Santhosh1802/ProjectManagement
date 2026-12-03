package com.Santhosh1802.ProjectManagement.gitops.dto;

import com.Santhosh1802.ProjectManagement.gitops.entity.GitLinkType;
import com.Santhosh1802.ProjectManagement.gitops.entity.GitProvider;

import java.time.Instant;
import java.util.UUID;

public record TaskGitLinkResponse(
        UUID id,
        UUID taskId,
        UUID projectId,
        UUID repositoryId,
        String repoFullName,
        GitProvider provider,
        GitLinkType linkType,
        String externalId,
        String title,
        String url,
        String branchName,
        String status,
        String authorName,
        String authorAvatarUrl,
        String ciStatus,
        String prReviewState,
        Instant createdAt,
        Instant updatedAt
) {}
