package com.Santhosh1802.ProjectManagement.analytics.entity;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "project_metric_snapshots",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_project_metric_snapshots_project_date",
                        columnNames = {"project_id", "snapshot_date"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectMetricSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(name = "total_tasks", nullable = false)
    private int totalTasks;

    @Column(name = "todo_tasks", nullable = false)
    private int todoTasks;

    @Column(name = "in_progress_tasks", nullable = false)
    private int inProgressTasks;

    @Column(name = "done_tasks", nullable = false)
    private int doneTasks;

    @Column(name = "cancelled_tasks", nullable = false)
    private int cancelledTasks;

    @Column(name = "overdue_tasks", nullable = false)
    private int overdueTasks;

    @Column(name = "logged_minutes", nullable = false)
    private long loggedMinutes;

    @Builder.Default
    @Column(name = "total_burn", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalBurn = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
