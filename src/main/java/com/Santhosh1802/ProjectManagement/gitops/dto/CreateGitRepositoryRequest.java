package com.Santhosh1802.ProjectManagement.gitops.dto;

import com.Santhosh1802.ProjectManagement.gitops.entity.GitProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateGitRepositoryRequest(
        @NotNull(message = "Git provider is required")
        GitProvider provider,

        @NotBlank(message = "Repository full name (owner/repo) is required")
        @Size(max = 255)
        String repoFullName,

        @NotBlank(message = "Repository URL is required")
        @Size(max = 500)
        String repoUrl,

        @Size(max = 120)
        String defaultBranch
) {}
