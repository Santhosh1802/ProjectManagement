package com.Santhosh1802.ProjectManagement.vibecoding.dto;

import com.Santhosh1802.ProjectManagement.vibecoding.entity.AiAgentTool;
import com.Santhosh1802.ProjectManagement.vibecoding.entity.AiReviewGateStatus;
import com.Santhosh1802.ProjectManagement.vibecoding.entity.AiVerificationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class VibeCodingDtos {

    private VibeCodingDtos() {}

    public record ProjectAiConfigResponse(
            UUID id,
            UUID projectId,
            boolean vibeCodingEnabled,
            AiAgentTool primaryAgentTool,
            String defaultModel,
            boolean requireHumanReviewGate,
            boolean requireVerificationPass,
            BigDecimal monthlyAiBudgetUsd,
            String architectureContext,
            String codingConstraints,
            String verificationCommands,
            Instant updatedAt
    ) {}

    public record UpdateProjectAiConfigRequest(
            boolean vibeCodingEnabled,
            @NotNull AiAgentTool primaryAgentTool,
            @NotBlank @Size(max = 100) String defaultModel,
            boolean requireHumanReviewGate,
            boolean requireVerificationPass,
            @DecimalMin("0.00") BigDecimal monthlyAiBudgetUsd,
            @Size(max = 20000) String architectureContext,
            @Size(max = 20000) String codingConstraints,
            @Size(max = 5000) String verificationCommands
    ) {}

    public record ProjectAiAnalyticsResponse(
            UUID projectId,
            boolean vibeCodingEnabled,
            long totalAgentRuns,
            long passedRuns,
            double verificationPassRate,
            long totalTokensUsed,
            BigDecimal totalCostUsd,
            BigDecimal monthlyAiBudgetUsd,
            Double budgetUtilizationPct,
            long humanVerifiedTasksCount,
            long needsReviewTasksCount
    ) {}

    public record TaskAiSpecResponse(
            UUID id,
            UUID taskId,
            UUID projectId,
            String promptBrief,
            String acceptanceCriteria,
            String targetFiles,
            AiReviewGateStatus reviewGateStatus,
            String verifiedByName,
            Instant verifiedAt,
            Instant updatedAt
    ) {}

    public record UpdateTaskAiSpecRequest(
            @Size(max = 20000) String promptBrief,
            @Size(max = 20000) String acceptanceCriteria,
            @Size(max = 5000) String targetFiles
    ) {}

    public record UpdateReviewGateRequest(
            @NotNull AiReviewGateStatus reviewGateStatus
    ) {}

    public record GeneratedAgentPromptBundleResponse(
            String taskKey,
            AiAgentTool recommendedTool,
            String recommendedModel,
            String markdownPrompt
    ) {}

    public record AiAgentRunResponse(
            UUID id,
            UUID taskId,
            UUID projectId,
            String triggeredByName,
            AiAgentTool agentTool,
            String modelName,
            String promptSummary,
            int filesChangedCount,
            long tokensUsed,
            BigDecimal estimatedCostUsd,
            AiVerificationStatus verificationStatus,
            String linkedPrUrl,
            String notes,
            Instant createdAt
    ) {}

    public record CreateAiAgentRunRequest(
            @NotNull AiAgentTool agentTool,
            @NotBlank @Size(max = 100) String modelName,
            @NotBlank @Size(max = 500) String promptSummary,
            @Min(0) int filesChangedCount,
            @Min(0) long tokensUsed,
            @DecimalMin("0.0000") BigDecimal estimatedCostUsd,
            @NotNull AiVerificationStatus verificationStatus,
            @Size(max = 500) String linkedPrUrl,
            @Size(max = 5000) String notes
    ) {}
}
