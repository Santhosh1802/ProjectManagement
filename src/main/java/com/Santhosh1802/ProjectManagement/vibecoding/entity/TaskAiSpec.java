package com.Santhosh1802.ProjectManagement.vibecoding.entity;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "task_ai_specs", indexes = {
        @Index(name = "idx_task_ai_specs_project_gate", columnList = "project_id, review_gate_status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskAiSpec {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspace workspace;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false, unique = true)
    private Task task;

    @Column(name = "prompt_brief", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String promptBrief = "";

    @Column(name = "acceptance_criteria", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String acceptanceCriteria = "";

    @Column(name = "target_files", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String targetFiles = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "review_gate_status", nullable = false, length = 30)
    @Builder.Default
    private AiReviewGateStatus reviewGateStatus = AiReviewGateStatus.NOT_STARTED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by_id")
    private User verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
