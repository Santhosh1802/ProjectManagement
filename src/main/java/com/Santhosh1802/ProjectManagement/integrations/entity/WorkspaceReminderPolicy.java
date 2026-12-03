package com.Santhosh1802.ProjectManagement.integrations.entity;

import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workspace_reminder_policies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkspaceReminderPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false, unique = true)
    private Workspace workspace;

    @Builder.Default
    @Column(name = "due_soon_enabled", nullable = false)
    private boolean dueSoonEnabled = true;

    @Builder.Default
    @Column(name = "due_soon_hours_before", nullable = false)
    private int dueSoonHoursBefore = 24;

    @Builder.Default
    @Column(name = "overdue_escalation_enabled", nullable = false)
    private boolean overdueEscalationEnabled = true;

    @Builder.Default
    @Column(name = "daily_digest_enabled", nullable = false)
    private boolean dailyDigestEnabled = false;

    @Builder.Default
    @Column(name = "digest_hour_utc", nullable = false)
    private int digestHourUtc = 9;

    @Column(name = "last_run_at")
    private Instant lastRunAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
