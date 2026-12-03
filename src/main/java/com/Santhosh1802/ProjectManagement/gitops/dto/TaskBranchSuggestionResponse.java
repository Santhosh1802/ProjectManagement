package com.Santhosh1802.ProjectManagement.gitops.dto;

public record TaskBranchSuggestionResponse(
        String taskKey,
        String branchName,
        String checkoutCommand,
        String defaultBaseBranch
) {}
