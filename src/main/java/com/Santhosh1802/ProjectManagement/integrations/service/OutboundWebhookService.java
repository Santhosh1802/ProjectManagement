package com.Santhosh1802.ProjectManagement.integrations.service;

import com.Santhosh1802.ProjectManagement.integrations.dto.CreateWebhookRequest;
import com.Santhosh1802.ProjectManagement.integrations.dto.UpdateWebhookRequest;
import com.Santhosh1802.ProjectManagement.integrations.dto.WebhookDeliveryLogResponse;
import com.Santhosh1802.ProjectManagement.integrations.dto.WebhookResponse;
import com.Santhosh1802.ProjectManagement.integrations.entity.WebhookDeliveryLog;
import com.Santhosh1802.ProjectManagement.integrations.entity.WebhookProvider;
import com.Santhosh1802.ProjectManagement.integrations.entity.WorkspaceWebhook;
import com.Santhosh1802.ProjectManagement.integrations.repository.WebhookDeliveryLogRepository;
import com.Santhosh1802.ProjectManagement.integrations.repository.WorkspaceWebhookRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.exception.WorkspaceNotFoundException;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OutboundWebhookService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final List<String> DEFAULT_EVENTS = List.of(
            "TASK_CREATED",
            "TASK_STATUS_CHANGED",
            "TASK_DUE_SOON",
            "TASK_OVERDUE"
    );

    private final WorkspaceWebhookRepository webhookRepository;
    private final WebhookDeliveryLogRepository deliveryLogRepository;
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OutboundWebhookService(
            WorkspaceWebhookRepository webhookRepository,
            WebhookDeliveryLogRepository deliveryLogRepository,
            WorkspaceRepository workspaceRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.webhookRepository = webhookRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.workspaceRepository = workspaceRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canViewWorkspaceIntegrations(#workspaceId, authentication)")
    public List<WebhookResponse> listWebhooks(@P("workspaceId") UUID workspaceId) {
        return webhookRepository.findByWorkspaceIdOrderByCreatedAtDesc(workspaceId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    @Transactional
    public WebhookResponse createWebhook(
            @P("workspaceId") UUID workspaceId,
            CreateWebhookRequest request,
            Authentication authentication
    ) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new WorkspaceNotFoundException("Workspace not found: " + workspaceId));
        User creator = authentication != null
                ? userRepository.findByEmail(authentication.getName()).orElse(null)
                : null;

        List<String> events = (request.getEventTypes() != null && !request.getEventTypes().isEmpty())
                ? request.getEventTypes()
                : DEFAULT_EVENTS;

        WorkspaceWebhook webhook = WorkspaceWebhook.builder()
                .workspace(workspace)
                .name(request.getName().trim())
                .provider(request.getProvider() != null ? request.getProvider() : WebhookProvider.CUSTOM)
                .targetUrl(request.getTargetUrl().trim())
                .signingSecret(generateSigningSecret())
                .eventTypes(String.join(",", events))
                .active(request.getActive() == null || request.getActive())
                .createdBy(creator)
                .build();

        return toResponse(webhookRepository.save(webhook));
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    @Transactional
    public WebhookResponse updateWebhook(
            @P("workspaceId") UUID workspaceId,
            UUID webhookId,
            UpdateWebhookRequest request
    ) {
        WorkspaceWebhook webhook = webhookRepository.findByIdAndWorkspaceId(webhookId, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Webhook not found"));

        if (request.getName() != null && !request.getName().isBlank()) {
            webhook.setName(request.getName().trim());
        }
        if (request.getProvider() != null) {
            webhook.setProvider(request.getProvider());
        }
        if (request.getTargetUrl() != null && !request.getTargetUrl().isBlank()) {
            webhook.setTargetUrl(request.getTargetUrl().trim());
        }
        if (request.getEventTypes() != null && !request.getEventTypes().isEmpty()) {
            webhook.setEventTypes(String.join(",", request.getEventTypes()));
        }
        if (request.getActive() != null) {
            webhook.setActive(request.getActive());
        }

        return toResponse(webhookRepository.save(webhook));
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    @Transactional
    public boolean deleteWebhook(@P("workspaceId") UUID workspaceId, UUID webhookId) {
        WorkspaceWebhook webhook = webhookRepository.findByIdAndWorkspaceId(webhookId, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Webhook not found"));
        webhookRepository.delete(webhook);
        return true;
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canViewWorkspaceIntegrations(#workspaceId, authentication)")
    public List<WebhookDeliveryLogResponse> listDeliveryLogs(
            @P("workspaceId") UUID workspaceId,
            UUID webhookId
    ) {
        webhookRepository.findByIdAndWorkspaceId(webhookId, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Webhook not found"));
        return deliveryLogRepository.findByWebhookIdOrderByDeliveredAtDesc(webhookId, PageRequest.of(0, 20))
                .stream()
                .map(this::toLogResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN') or @integrationAuthorization.canManageWorkspaceIntegrations(#workspaceId, authentication)")
    @Transactional
    public WebhookDeliveryLogResponse sendTestPing(@P("workspaceId") UUID workspaceId, UUID webhookId) {
        WorkspaceWebhook webhook = webhookRepository.findByIdAndWorkspaceId(webhookId, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Webhook not found"));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("message", "Test event from DevFlow Workspace Integrations");
        payload.put("workspaceId", workspaceId.toString());
        payload.put("webhookName", webhook.getName());
        payload.put("timestamp", Instant.now().toString());
        WebhookDeliveryLog log = deliver(webhook, "TEST_PING", payload);
        return toLogResponse(log);
    }

    @Transactional
    public int dispatchWorkspaceEvent(UUID workspaceId, String eventType, Map<String, Object> payload) {
        List<WorkspaceWebhook> activeHooks = webhookRepository.findByWorkspaceIdAndActiveTrue(workspaceId);
        int sent = 0;
        for (WorkspaceWebhook hook : activeHooks) {
            List<String> subscribed = parseEventTypes(hook.getEventTypes());
            if (subscribed.contains(eventType) || subscribed.contains("*")) {
                deliver(hook, eventType, payload);
                sent++;
            }
        }
        return sent;
    }

    private WebhookDeliveryLog deliver(WorkspaceWebhook webhook, String eventType, Map<String, Object> payload) {
        long startNs = System.nanoTime();
        String status = "FAILED";
        Integer httpStatus = null;
        String snippet;

        try {
            String body = buildPayloadBody(webhook.getProvider(), eventType, payload);
            String signature = computeHmacSha256(webhook.getSigningSecret(), body);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(webhook.getTargetUrl()))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .header("X-DevFlow-Event", eventType)
                    .header("X-DevFlow-Signature", "sha256=" + signature)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            httpStatus = resp.statusCode();
            status = (httpStatus >= 200 && httpStatus < 300) ? "SUCCESS" : "FAILED";
            String rawBody = resp.body() != null ? resp.body().trim() : "";
            snippet = rawBody.length() > 450 ? rawBody.substring(0, 450) : rawBody;
            if (snippet.isEmpty()) {
                snippet = "HTTP " + httpStatus;
            }
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            snippet = msg.length() > 450 ? msg.substring(0, 450) : msg;
        }

        int latencyMs = (int) Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
        WebhookDeliveryLog log = WebhookDeliveryLog.builder()
                .webhook(webhook)
                .eventType(eventType)
                .status(status)
                .httpStatus(httpStatus)
                .responseSnippet(snippet)
                .latencyMs(latencyMs)
                .build();
        return deliveryLogRepository.save(log);
    }

    private String buildPayloadBody(WebhookProvider provider, String eventType, Map<String, Object> payload) {
        if (provider == WebhookProvider.SLACK || provider == WebhookProvider.MICROSOFT_TEAMS) {
            String summary = payload.getOrDefault("message", eventType + " triggered in DevFlow").toString();
            Map<String, Object> chatBody = new LinkedHashMap<>();
            chatBody.put("text", "[DevFlow · " + eventType + "] " + summary);
            return objectMapper.writeValueAsString(chatBody);
        }
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("event", eventType);
        envelope.put("occurredAt", Instant.now().toString());
        envelope.put("data", payload);
        return objectMapper.writeValueAsString(envelope);
    }

    private String computeHmacSha256(String secret, String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }

    private String generateSigningSecret() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return "whsec_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String maskSecret(String secret) {
        if (secret == null || secret.length() <= 10) {
            return "whsec_****";
        }
        return secret.substring(0, 10) + "••••••••" + secret.substring(secret.length() - 4);
    }

    private List<String> parseEventTypes(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private WebhookResponse toResponse(WorkspaceWebhook w) {
        return WebhookResponse.builder()
                .id(w.getId())
                .workspaceId(w.getWorkspace().getId())
                .name(w.getName())
                .provider(w.getProvider())
                .targetUrl(w.getTargetUrl())
                .signingSecretPreview(maskSecret(w.getSigningSecret()))
                .eventTypes(parseEventTypes(w.getEventTypes()))
                .active(w.isActive())
                .createdAt(w.getCreatedAt())
                .updatedAt(w.getUpdatedAt())
                .build();
    }

    private WebhookDeliveryLogResponse toLogResponse(WebhookDeliveryLog l) {
        return WebhookDeliveryLogResponse.builder()
                .id(l.getId())
                .webhookId(l.getWebhook().getId())
                .eventType(l.getEventType())
                .status(l.getStatus())
                .httpStatus(l.getHttpStatus())
                .responseSnippet(l.getResponseSnippet())
                .latencyMs(l.getLatencyMs())
                .deliveredAt(l.getDeliveredAt())
                .build();
    }
}
