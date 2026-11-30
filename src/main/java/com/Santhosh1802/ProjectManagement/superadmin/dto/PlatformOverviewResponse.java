package com.Santhosh1802.ProjectManagement.superadmin.dto;

import com.Santhosh1802.ProjectManagement.platform.kafka.KafkaPipelineStatusService;

public record PlatformOverviewResponse(
        long totalUsers,
        long activeUsers,
        long verifiedUsers,
        long totalWorkspaces,
        long organizationWorkspaces,
        long personalWorkspaces,
        long activeWorkspaces,
        long suspendedWorkspaces,
        long totalProjects,
        long totalTasks,
        long totalWorkflowExecutions,
        KafkaPipelineStatusService.KafkaStatusSnapshot kafkaStatus
) {
}
