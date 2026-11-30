package com.Santhosh1802.ProjectManagement.workflow.column.entity;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "project_workflow_columns",
        indexes = {
                @Index(
                        name = "idx_workflow_columns_project_order",
                        columnList = "project_id, is_archived, sort_order, created_at"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectWorkflowColumn {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "description", length = 300)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_category", nullable = false, length = 32)
    private TaskStatus statusCategory;

    @Builder.Default
    @Column(name = "color", nullable = false, length = 32)
    private String color = "#64748b";

    @Column(name = "wip_limit")
    private Integer wipLimit;

    @Builder.Default
    @Column(name = "enforce_wip_limit", nullable = false)
    private boolean enforceWipLimit = false;

    @Builder.Default
    @Column(name = "is_archived", nullable = false)
    private boolean archived = false;

    @Builder.Default
    @Column(name = "is_system_default", nullable = false)
    private boolean systemDefault = false;

    @Builder.Default
    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    @Column(name = "created_by_id")
    private UUID createdById;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
