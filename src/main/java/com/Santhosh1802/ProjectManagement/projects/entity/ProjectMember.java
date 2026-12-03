package com.Santhosh1802.ProjectManagement.projects.entity;


import com.Santhosh1802.ProjectManagement.users.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "project_members",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_project_member_user_project",
                        columnNames = {"user_id", "project_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectMember {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;
    @Enumerated(EnumType.STRING)
    @Column(name = "project_role", nullable = false)
    private ProjectRole projectRole;
    @Column(name = "weekly_capacity_hours", nullable = false, precision = 5, scale = 2, columnDefinition = "numeric(5,2) default 40.00")
    private BigDecimal weeklyCapacityHours = new BigDecimal("40.00");
    @Column(name = "hourly_rate", precision = 10, scale = 2)
    private BigDecimal hourlyRate;
    @CreationTimestamp
    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    public ProjectMember(
            UUID id,
            User user,
            Project project,
            ProjectRole projectRole,
            Instant joinedAt
    ) {
        this(id, user, project, projectRole, new BigDecimal("40.00"), null, joinedAt);
    }
}
