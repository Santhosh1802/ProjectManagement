package com.Santhosh1802.ProjectManagement.vibecoding.entity;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "project_ai_configs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectAiConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspace workspace;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false, unique = true)
    private Project project;

    @Column(name = "vibe_coding_enabled", nullable = false)
    @Builder.Default
    private boolean vibeCodingEnabled = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_agent_tool", nullable = false, length = 60)
    @Builder.Default
    private AiAgentTool primaryAgentTool = AiAgentTool.ANTIGRAVITY;

    @Column(name = "default_model", nullable = false, length = 100)
    @Builder.Default
    private String defaultModel = "gemini-2.5-pro";

    @Column(name = "require_human_review_gate", nullable = false)
    @Builder.Default
    private boolean requireHumanReviewGate = true;

    @Column(name = "require_verification_pass", nullable = false)
    @Builder.Default
    private boolean requireVerificationPass = true;

    @Column(name = "monthly_ai_budget_usd", precision = 12, scale = 2)
    private BigDecimal monthlyAiBudgetUsd;

    @Column(name = "architecture_context", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String architectureContext = "";

    @Column(name = "coding_constraints", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String codingConstraints = "";

    @Column(name = "verification_commands", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String verificationCommands = "";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by_id")
    private User updatedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
