package com.Santhosh1802.ProjectManagement.projects.entity;


import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "projects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false,unique = true)
    private String name;
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProjectStatus projectStatus;
    @Column(name="start_date",nullable = false,updatable = false)
    private Instant startDate;
    @Column(name = "due_date",nullable = false)
    private Instant dueDate;
    @ManyToOne
    @JoinColumn(name = "owner_id",nullable = false)
    private User owner;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id")
    private com.Santhosh1802.ProjectManagement.workspace.entity.Workspace workspace;
    @Column(name = "budget_amount", precision = 14, scale = 2)
    private BigDecimal budgetAmount;
    @Column(name = "budget_currency", nullable = false, length = 8, columnDefinition = "varchar(8) default 'USD'")
    private String budgetCurrency = "USD";
    @Column(name = "default_hourly_rate", precision = 10, scale = 2)
    private BigDecimal defaultHourlyRate;
    @Column(name = "budget_alert_threshold", nullable = false, columnDefinition = "integer default 80")
    private Integer budgetAlertThreshold = 80;
    @CreationTimestamp
    @Column(name = "created_at",nullable = false,updatable = false)
    private Instant createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at",nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Task> tasks;

    @OneToMany(mappedBy = "project",cascade = CascadeType.ALL,orphanRemoval = true)
    private List<ProjectMember> members;

    public Project(
            UUID id,
            String name,
            String description,
            ProjectStatus projectStatus,
            Instant startDate,
            Instant dueDate,
            User owner,
            com.Santhosh1802.ProjectManagement.workspace.entity.Workspace workspace,
            Instant createdAt,
            Instant updatedAt,
            List<Task> tasks,
            List<ProjectMember> members
    ) {
        this(id, name, description, projectStatus, startDate, dueDate, owner, workspace,
                null, "USD", null, 80, createdAt, updatedAt, tasks, members);
    }
}
