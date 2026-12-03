package com.Santhosh1802.ProjectManagement.vibecoding.entity;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ai_agent_runs", indexes = {
        @Index(name = "idx_ai_agent_runs_task_created", columnList = "task_id, created_at"),
        @Index(name = "idx_ai_agent_runs_project_created", columnList = "project_id, created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiAgentRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspace workspace;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "triggered_by_id")
    private User triggeredBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_tool", nullable = false, length = 60)
    private AiAgentTool agentTool;

    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;

    @Column(name = "prompt_summary", nullable = false, length = 500)
    private String promptSummary;

    @Column(name = "files_changed_count", nullable = false)
    @Builder.Default
    private int filesChangedCount = 0;

    @Column(name = "tokens_used", nullable = false)
    @Builder.Default
    private long tokensUsed = 0L;

    @Column(name = "estimated_cost_usd", nullable = false, precision = 10, scale = 4)
    @Builder.Default
    private BigDecimal estimatedCostUsd = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    @Builder.Default
    private AiVerificationStatus verificationStatus = AiVerificationStatus.PENDING;

    @Column(name = "linked_pr_url", length = 500)
    private String linkedPrUrl;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
