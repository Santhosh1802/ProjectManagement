package com.Santhosh1802.ProjectManagement.gitops.entity;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "task_git_links",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_task_git_link", columnNames = {"task_id", "link_type", "external_id"})
        },
        indexes = {
                @Index(name = "idx_task_git_links_task_id", columnList = "task_id"),
                @Index(name = "idx_task_git_links_project_id", columnList = "project_id")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskGitLink {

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
    @JoinColumn(name = "repository_id")
    private ProjectGitRepository repository;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GitProvider provider;

    @Enumerated(EnumType.STRING)
    @Column(name = "link_type", nullable = false, length = 20)
    private GitLinkType linkType;

    @Column(name = "external_id", nullable = false, length = 160)
    private String externalId;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(length = 600)
    private String url;

    @Column(name = "branch_name", length = 255)
    private String branchName;

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String status = "OPEN";

    @Column(name = "author_name", length = 160)
    private String authorName;

    @Column(name = "author_avatar_url", length = 500)
    private String authorAvatarUrl;

    @Column(name = "ci_status", length = 40)
    private String ciStatus;

    @Column(name = "pr_review_state", length = 40)
    private String prReviewState;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
