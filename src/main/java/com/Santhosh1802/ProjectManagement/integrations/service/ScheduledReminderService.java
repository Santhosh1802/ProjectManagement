package com.Santhosh1802.ProjectManagement.integrations.service;

import com.Santhosh1802.ProjectManagement.integrations.dto.ReminderPolicyResponse;
import com.Santhosh1802.ProjectManagement.integrations.dto.ReminderRunResultResponse;
import com.Santhosh1802.ProjectManagement.integrations.dto.UpdateReminderPolicyRequest;
import com.Santhosh1802.ProjectManagement.integrations.entity.WorkspaceReminderPolicy;
import com.Santhosh1802.ProjectManagement.integrations.repository.WorkspaceReminderPolicyRepository;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.exception.WorkspaceNotFoundException;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ScheduledReminderService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledReminderService.class);

    private final WorkspaceReminderPolicyRepository policyRepository;
    private final WorkspaceRepository workspaceRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final OutboundWebhookService outboundWebhookService;

    public ScheduledReminderService(
            WorkspaceReminderPolicyRepository policyRepository,
            WorkspaceRepository workspaceRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            OutboundWebhookService outboundWebhookService
    ) {
        this.policyRepository = policyRepository;
        this.workspaceRepository = workspaceRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.outboundWebhookService = outboundWebhookService;
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canViewWorkspaceIntegrations(#workspaceId, authentication)")
    public ReminderPolicyResponse getPolicy(@P("workspaceId") UUID workspaceId) {
        WorkspaceReminderPolicy policy = policyRepository.findByWorkspaceId(workspaceId)
                .orElseGet(() -> WorkspaceReminderPolicy.builder()
                        .dueSoonEnabled(true)
                        .dueSoonHoursBefore(24)
                        .overdueEscalationEnabled(true)
                        .dailyDigestEnabled(false)
                        .digestHourUtc(9)
                        .build());
        return toResponse(workspaceId, policy);
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    @Transactional
    public ReminderPolicyResponse updatePolicy(
            @P("workspaceId") UUID workspaceId,
            UpdateReminderPolicyRequest request
    ) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found: " + workspaceId));

        WorkspaceReminderPolicy policy = policyRepository.findByWorkspaceId(workspaceId)
                .orElseGet(() -> WorkspaceReminderPolicy.builder().workspace(workspace).build());

        if (request.getDueSoonEnabled() != null) {
            policy.setDueSoonEnabled(request.getDueSoonEnabled());
        }
        if (request.getDueSoonHoursBefore() != null) {
            policy.setDueSoonHoursBefore(request.getDueSoonHoursBefore());
        }
        if (request.getOverdueEscalationEnabled() != null) {
            policy.setOverdueEscalationEnabled(request.getOverdueEscalationEnabled());
        }
        if (request.getDailyDigestEnabled() != null) {
            policy.setDailyDigestEnabled(request.getDailyDigestEnabled());
        }
        if (request.getDigestHourUtc() != null) {
            policy.setDigestHourUtc(request.getDigestHourUtc());
        }

        WorkspaceReminderPolicy saved = policyRepository.save(policy);
        return toResponse(workspaceId, saved);
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    @Transactional
    public ReminderRunResultResponse triggerSweepNow(@P("workspaceId") UUID workspaceId) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found: " + workspaceId));
        WorkspaceReminderPolicy policy = policyRepository.findByWorkspaceId(workspaceId)
                .orElseGet(() -> policyRepository.save(
                        WorkspaceReminderPolicy.builder().workspace(workspace).build()
                ));
        return executeWorkspaceSweep(policy);
    }

    @Scheduled(cron = "${app.reminders.cron:0 0 * * * *}")
    @Transactional
    public void runScheduledReminderSweep() {
        List<WorkspaceReminderPolicy> policies = policyRepository.findAll();
        for (WorkspaceReminderPolicy policy : policies) {
            if (!policy.isDueSoonEnabled() && !policy.isOverdueEscalationEnabled()) {
                continue;
            }
            try {
                executeWorkspaceSweep(policy);
            } catch (Exception ex) {
                log.warn("Scheduled reminder sweep failed for workspace {}: {}",
                        policy.getWorkspace().getId(), ex.getMessage());
            }
        }
    }

    private ReminderRunResultResponse executeWorkspaceSweep(WorkspaceReminderPolicy policy) {
        UUID workspaceId = policy.getWorkspace().getId();
        List<Project> projects = projectRepository.findByWorkspaceId(workspaceId);
        Instant now = Instant.now();
        int dueSoonCount = 0;
        int overdueCount = 0;
        int webhooksDispatched = 0;

        if (!projects.isEmpty()) {
            List<UUID> projectIds = projects.stream().map(Project::getId).toList();
            List<Task> tasks = taskRepository.findByProjectIdIn(projectIds);
            Instant dueSoonHorizon = now.plus(Duration.ofHours(policy.getDueSoonHoursBefore()));

            for (Task t : tasks) {
                if (t.getDueDate() == null
                        || t.getTaskStatus() == TaskStatus.DONE
                        || t.getTaskStatus() == TaskStatus.CANCELLED) {
                    continue;
                }
                if (t.getDueDate().isBefore(now)) {
                    overdueCount++;
                } else if (!t.getDueDate().isAfter(dueSoonHorizon)) {
                    dueSoonCount++;
                }
            }

            if (policy.isOverdueEscalationEnabled() && overdueCount > 0) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("workspaceId", workspaceId.toString());
                payload.put("overdueTaskCount", overdueCount);
                payload.put("message", overdueCount + " overdue task(s) require attention in workspace " + policy.getWorkspace().getName());
                webhooksDispatched += outboundWebhookService.dispatchWorkspaceEvent(workspaceId, "TASK_OVERDUE", payload);
            }

            if (policy.isDueSoonEnabled() && dueSoonCount > 0) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("workspaceId", workspaceId.toString());
                payload.put("dueSoonTaskCount", dueSoonCount);
                payload.put("windowHours", policy.getDueSoonHoursBefore());
                payload.put("message", dueSoonCount + " task(s) are due within " + policy.getDueSoonHoursBefore() + "h in workspace " + policy.getWorkspace().getName());
                webhooksDispatched += outboundWebhookService.dispatchWorkspaceEvent(workspaceId, "TASK_DUE_SOON", payload);
            }
        }

        policy.setLastRunAt(now);
        policyRepository.save(policy);

        return ReminderRunResultResponse.builder()
                .workspaceId(workspaceId)
                .dueSoonCount(dueSoonCount)
                .overdueCount(overdueCount)
                .webhooksDispatched(webhooksDispatched)
                .executedAt(now)
                .build();
    }

    private ReminderPolicyResponse toResponse(UUID workspaceId, WorkspaceReminderPolicy p) {
        return ReminderPolicyResponse.builder()
                .workspaceId(workspaceId)
                .dueSoonEnabled(p.isDueSoonEnabled())
                .dueSoonHoursBefore(p.getDueSoonHoursBefore())
                .overdueEscalationEnabled(p.isOverdueEscalationEnabled())
                .dailyDigestEnabled(p.isDailyDigestEnabled())
                .digestHourUtc(p.getDigestHourUtc())
                .lastRunAt(p.getLastRunAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
