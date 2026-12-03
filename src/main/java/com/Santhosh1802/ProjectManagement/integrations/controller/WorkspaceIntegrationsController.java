package com.Santhosh1802.ProjectManagement.integrations.controller;

import com.Santhosh1802.ProjectManagement.integrations.dto.CreateWebhookRequest;
import com.Santhosh1802.ProjectManagement.integrations.dto.ReminderPolicyResponse;
import com.Santhosh1802.ProjectManagement.integrations.dto.ReminderRunResultResponse;
import com.Santhosh1802.ProjectManagement.integrations.dto.UpdateReminderPolicyRequest;
import com.Santhosh1802.ProjectManagement.integrations.dto.UpdateWebhookRequest;
import com.Santhosh1802.ProjectManagement.integrations.dto.WebhookDeliveryLogResponse;
import com.Santhosh1802.ProjectManagement.integrations.dto.WebhookResponse;
import com.Santhosh1802.ProjectManagement.integrations.service.OutboundWebhookService;
import com.Santhosh1802.ProjectManagement.integrations.service.ScheduledReminderService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/integrations")
@Validated
public class WorkspaceIntegrationsController {

    private final OutboundWebhookService webhookService;
    private final ScheduledReminderService reminderService;

    public WorkspaceIntegrationsController(
            OutboundWebhookService webhookService,
            ScheduledReminderService reminderService
    ) {
        this.webhookService = webhookService;
        this.reminderService = reminderService;
    }

    @GetMapping("/webhooks")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canViewWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<List<WebhookResponse>>> listWebhooks(@PathVariable UUID workspaceId) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Webhooks retrieved successfully",
                webhookService.listWebhooks(workspaceId)
        ));
    }

    @PostMapping("/webhooks")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<WebhookResponse>> createWebhook(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody CreateWebhookRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Webhook created successfully",
                webhookService.createWebhook(workspaceId, request, authentication)
        ));
    }

    @PatchMapping("/webhooks/{webhookId}")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<WebhookResponse>> updateWebhook(
            @PathVariable UUID workspaceId,
            @PathVariable UUID webhookId,
            @Valid @RequestBody UpdateWebhookRequest request
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Webhook updated successfully",
                webhookService.updateWebhook(workspaceId, webhookId, request)
        ));
    }

    @DeleteMapping("/webhooks/{webhookId}")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<Boolean>> deleteWebhook(
            @PathVariable UUID workspaceId,
            @PathVariable UUID webhookId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Webhook deleted successfully",
                webhookService.deleteWebhook(workspaceId, webhookId)
        ));
    }

    @PostMapping("/webhooks/{webhookId}/test")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<WebhookDeliveryLogResponse>> testWebhook(
            @PathVariable UUID workspaceId,
            @PathVariable UUID webhookId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Test webhook ping dispatched",
                webhookService.sendTestPing(workspaceId, webhookId)
        ));
    }

    @GetMapping("/webhooks/{webhookId}/logs")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canViewWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<List<WebhookDeliveryLogResponse>>> listDeliveryLogs(
            @PathVariable UUID workspaceId,
            @PathVariable UUID webhookId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Webhook delivery logs retrieved successfully",
                webhookService.listDeliveryLogs(workspaceId, webhookId)
        ));
    }

    @GetMapping("/reminders")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canViewWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<ReminderPolicyResponse>> getReminderPolicy(@PathVariable UUID workspaceId) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Reminder policy retrieved successfully",
                reminderService.getPolicy(workspaceId)
        ));
    }

    @PutMapping("/reminders")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<ReminderPolicyResponse>> updateReminderPolicy(
            @PathVariable UUID workspaceId,
            @Valid @RequestBody UpdateReminderPolicyRequest request
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Reminder policy updated successfully",
                reminderService.updatePolicy(workspaceId, request)
        ));
    }

    @PostMapping("/reminders/run-now")
    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    public ResponseEntity<ApiResponse<ReminderRunResultResponse>> triggerReminderSweep(@PathVariable UUID workspaceId) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Reminder sweep executed successfully",
                reminderService.triggerSweepNow(workspaceId)
        ));
    }
}
