package com.Santhosh1802.ProjectManagement.gitops.controller;

import com.Santhosh1802.ProjectManagement.gitops.dto.GitWebhookIngestResponse;
import com.Santhosh1802.ProjectManagement.gitops.service.GitWebhookIngestionService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/webhooks/git")
public class GitWebhookController {

    private final GitWebhookIngestionService webhookIngestionService;

    public GitWebhookController(GitWebhookIngestionService webhookIngestionService) {
        this.webhookIngestionService = webhookIngestionService;
    }

    @PostMapping("/{provider}")
    public ResponseEntity<ApiResponse<GitWebhookIngestResponse>> receiveWebhook(
            @PathVariable String provider,
            @RequestHeader(value = "X-GitHub-Event", required = false) String githubEvent,
            @RequestHeader(value = "X-Gitlab-Event", required = false) String gitlabEvent,
            @RequestHeader(value = "X-Event-Key", required = false) String bitbucketEvent,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String hubSignature256,
            @RequestHeader(value = "X-Gitlab-Token", required = false) String gitlabToken,
            @RequestBody String rawPayload
    ) {
        String eventHeader = githubEvent != null ? githubEvent
                : (gitlabEvent != null ? gitlabEvent : bitbucketEvent);

        GitWebhookIngestResponse result = webhookIngestionService.ingestWebhook(
                provider,
                eventHeader,
                hubSignature256,
                gitlabToken,
                rawPayload
        );

        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Git webhook processed successfully",
                result
        ));
    }
}
