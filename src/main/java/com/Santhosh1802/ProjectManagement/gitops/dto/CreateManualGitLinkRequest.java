package com.Santhosh1802.ProjectManagement.gitops.dto;

import com.Santhosh1802.ProjectManagement.gitops.entity.GitLinkType;
import com.Santhosh1802.ProjectManagement.gitops.entity.GitProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateManualGitLinkRequest(
        @NotNull(message = "Git provider is required")
        GitProvider provider,

        @NotNull(message = "Link type is required")
        GitLinkType linkType,

        @NotBlank(message = "External identifier (PR #, commit SHA, or branch) is required")
        @Size(max = 160)
        String externalId,

        @NotBlank(message = "Title is required")
        @Size(max = 300)
        String title,

        @Size(max = 600)
        String url,

        @Size(max = 255)
        String branchName,

        @Size(max = 40)
        String status,

        @Size(max = 40)
        String ciStatus,

        @Size(max = 40)
        String prReviewState,

        UUID repositoryId
) {}
