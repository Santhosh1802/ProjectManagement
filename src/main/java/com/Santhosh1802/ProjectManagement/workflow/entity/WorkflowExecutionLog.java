package com.Santhosh1802.ProjectManagement.workflow.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "workflow_execution_logs",
        indexes = {
                @Index(name = "idx_workflow_logs_rule_id", columnList = "rule_id"),
                @Index(name = "idx_workflow_logs_project_id", columnList = "project_id"),
                @Index(name = "idx_workflow_logs_task_id", columnList = "task_id"),
                @Index(name = "idx_workflow_logs_executed_at", columnList = "executed_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkflowExecutionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    private WorkflowRule rule;

    @Column(name = "rule_name", nullable = false, length = 150)
    private String ruleName;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(name = "task_id", nullable = false)
    private UUID taskId;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false, length = 50)
    private RuleTriggerType triggerType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ExecutionStatus status;

    @Column(name = "actions_executed_json", columnDefinition = "TEXT")
    private String actionsExecutedJson;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "executed_at", nullable = false, updatable = false)
    private Instant executedAt;
}
