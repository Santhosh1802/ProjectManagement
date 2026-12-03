package com.Santhosh1802.ProjectManagement.gitops.service;

import com.Santhosh1802.ProjectManagement.gitops.dto.GitWebhookIngestResponse;
import com.Santhosh1802.ProjectManagement.gitops.entity.GitLinkType;
import com.Santhosh1802.ProjectManagement.gitops.entity.GitProvider;
import com.Santhosh1802.ProjectManagement.gitops.entity.ProjectGitRepository;
import com.Santhosh1802.ProjectManagement.gitops.entity.TaskGitLink;
import com.Santhosh1802.ProjectManagement.gitops.repository.ProjectGitRepositoryRepository;
import com.Santhosh1802.ProjectManagement.gitops.repository.TaskGitLinkRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.workflow.entity.RuleTriggerType;
import com.Santhosh1802.ProjectManagement.workflow.service.WorkflowEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GitWebhookIngestionService {

    private static final Logger log = LoggerFactory.getLogger(GitWebhookIngestionService.class);

    private static final Pattern UUID_PATTERN = Pattern.compile(
            "\\b[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\b"
    );
    private static final Pattern SHORT_KEY_PATTERN = Pattern.compile(
            "(?i)\\bTASK-([0-9a-f]{8})\\b"
    );

    private final ProjectGitRepositoryRepository repoRepository;
    private final TaskGitLinkRepository linkRepository;
    private final TaskRepository taskRepository;
    private final WorkflowEngine workflowEngine;
    private final ObjectMapper objectMapper;

    public GitWebhookIngestionService(
            ProjectGitRepositoryRepository repoRepository,
            TaskGitLinkRepository linkRepository,
            TaskRepository taskRepository,
            WorkflowEngine workflowEngine,
            ObjectMapper objectMapper
    ) {
        this.repoRepository = repoRepository;
        this.linkRepository = linkRepository;
        this.taskRepository = taskRepository;
        this.workflowEngine = workflowEngine;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public GitWebhookIngestResponse ingestWebhook(
            String providerRaw,
            String eventHeader,
            String hubSignature256,
            String gitlabToken,
            String rawPayload
    ) {
        GitProvider provider = parseProvider(providerRaw);
        Map<String, Object> payload = parseJson(rawPayload);

        String repoFullName = extractRepoFullName(provider, payload);
        if (repoFullName == null || repoFullName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Repository full name missing in webhook payload");
        }

        List<ProjectGitRepository> candidates = repoRepository
                .findByProviderAndRepoFullNameIgnoreCaseAndIsActiveTrue(provider, repoFullName);
        if (candidates.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No active project repository registered for " + repoFullName);
        }

        List<ProjectGitRepository> verifiedRepos = candidates.stream()
                .filter(repo -> verifySignature(provider, repo.getWebhookSecret(), rawPayload, hubSignature256, gitlabToken))
                .toList();

        if (verifiedRepos.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook signature");
        }

        String normalizedEvent = normalizeEventType(provider, eventHeader, payload);
        int linksUpserted = 0;
        int triggersFired = 0;
        Set<UUID> matchedTaskIds = new LinkedHashSet<>();

        for (ProjectGitRepository repo : verifiedRepos) {
            List<Task> projectTasks = taskRepository.findByProjectId(repo.getProject().getId());
            if (projectTasks.isEmpty()) {
                continue;
            }

            ParsedGitEvent parsed = parseGitEvent(provider, normalizedEvent, payload);
            List<Task> matchedTasks = matchTasks(projectTasks, parsed.searchTexts());

            for (Task task : matchedTasks) {
                matchedTaskIds.add(task.getId());
                upsertLink(repo, task, parsed);
                linksUpserted++;

                if (parsed.workflowTrigger() != null) {
                    try {
                        workflowEngine.processTrigger(
                                parsed.workflowTrigger(),
                                repo.getProject().getId(),
                                task.getId()
                        );
                        triggersFired++;
                    } catch (Exception ex) {
                        log.warn("Workflow trigger {} failed for task {}: {}",
                                parsed.workflowTrigger(), task.getId(), ex.getMessage());
                    }
                }
            }
        }

        return new GitWebhookIngestResponse(
                provider.name(),
                normalizedEvent,
                repoFullName,
                matchedTaskIds.size(),
                linksUpserted,
                triggersFired,
                new ArrayList<>(matchedTaskIds)
        );
    }

    private void upsertLink(ProjectGitRepository repo, Task task, ParsedGitEvent parsed) {
        TaskGitLink link = linkRepository
                .findByTaskIdAndLinkTypeAndExternalId(task.getId(), parsed.linkType(), parsed.externalId())
                .orElseGet(() -> TaskGitLink.builder()
                        .workspace(repo.getWorkspace())
                        .project(repo.getProject())
                        .task(task)
                        .repository(repo)
                        .provider(repo.getProvider())
                        .linkType(parsed.linkType())
                        .externalId(parsed.externalId())
                        .build());

        link.setTitle(truncate(parsed.title(), 300));
        link.setUrl(parsed.url());
        link.setBranchName(parsed.branchName());
        link.setStatus(parsed.status());
        link.setAuthorName(parsed.authorName());
        if (parsed.ciStatus() != null) {
            link.setCiStatus(parsed.ciStatus());
        }
        if (parsed.prReviewState() != null) {
            link.setPrReviewState(parsed.prReviewState());
        }
        linkRepository.save(link);
    }

    private List<Task> matchTasks(List<Task> projectTasks, List<String> texts) {
        Set<UUID> fullUuids = new HashSet<>();
        Set<String> shortPrefixes = new HashSet<>();

        for (String text : texts) {
            if (text == null || text.isBlank()) continue;
            Matcher uuidMatcher = UUID_PATTERN.matcher(text);
            while (uuidMatcher.find()) {
                try {
                    fullUuids.add(UUID.fromString(uuidMatcher.group()));
                } catch (IllegalArgumentException ignored) {
                }
            }
            Matcher shortMatcher = SHORT_KEY_PATTERN.matcher(text);
            while (shortMatcher.find()) {
                shortPrefixes.add(shortMatcher.group(1).toLowerCase(Locale.ROOT));
            }
        }

        if (fullUuids.isEmpty() && shortPrefixes.isEmpty()) {
            return List.of();
        }

        return projectTasks.stream()
                .filter(t -> fullUuids.contains(t.getId())
                        || shortPrefixes.contains(t.getId().toString().substring(0, 8).toLowerCase(Locale.ROOT)))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private ParsedGitEvent parseGitEvent(GitProvider provider, String eventType, Map<String, Object> payload) {
        String lower = eventType.toLowerCase(Locale.ROOT);

        // Pull Request / Merge Request events
        if (lower.contains("pull_request") || lower.contains("merge_request") || lower.contains("pullrequest")) {
            Map<String, Object> pr = asMap(payload.get("pull_request"));
            if (pr.isEmpty()) pr = asMap(payload.get("object_attributes"));
            if (pr.isEmpty()) pr = asMap(payload.get("pullrequest"));

            String action = str(payload.get("action"));
            if (action.isEmpty()) action = str(pr.get("action"));
            boolean merged = Boolean.TRUE.equals(pr.get("merged"))
                    || "merged".equalsIgnoreCase(str(pr.get("state")))
                    || "merge".equalsIgnoreCase(action)
                    || lower.contains("fulfilled");

            String number = firstNonBlank(str(pr.get("number")), str(pr.get("iid")), str(pr.get("id")), "PR");
            String title = firstNonBlank(str(pr.get("title")), "Pull Request #" + number);
            String body = firstNonBlank(str(pr.get("body")), str(pr.get("description")));
            String url = firstNonBlank(str(pr.get("html_url")), str(pr.get("url")));
            String branch = firstNonBlank(
                    str(asMap(pr.get("head")).get("ref")),
                    str(pr.get("source_branch")),
                    str(asMap(asMap(pr.get("source")).get("branch")).get("name"))
            );
            String author = firstNonBlank(
                    str(asMap(pr.get("user")).get("login")),
                    str(asMap(payload.get("user")).get("username")),
                    str(asMap(payload.get("actor")).get("display_name")),
                    "Developer"
            );

            String status = merged ? "MERGED" : ("closed".equalsIgnoreCase(action) ? "CLOSED" : "OPEN");
            RuleTriggerType trigger = merged
                    ? RuleTriggerType.GIT_PR_MERGED
                    : (("opened".equalsIgnoreCase(action) || "open".equalsIgnoreCase(action) || lower.contains("created"))
                    ? RuleTriggerType.GIT_PR_OPENED
                    : null);

            return new ParsedGitEvent(
                    GitLinkType.PULL_REQUEST,
                    "PR-" + number,
                    "#" + number + " " + title,
                    url,
                    branch,
                    status,
                    author,
                    null,
                    merged ? "APPROVED" : "PENDING",
                    trigger,
                    List.of(branch, title, body)
            );
        }

        // CI / Check Run / Workflow Run / Pipeline events
        if (lower.contains("check_run") || lower.contains("workflow_run") || lower.contains("pipeline") || lower.contains("commit_status")) {
            Map<String, Object> run = asMap(payload.get("workflow_run"));
            if (run.isEmpty()) run = asMap(payload.get("check_run"));
            if (run.isEmpty()) run = asMap(payload.get("object_attributes"));

            String runId = firstNonBlank(str(run.get("id")), UUID.randomUUID().toString().substring(0, 8));
            String name = firstNonBlank(str(run.get("name")), "CI Pipeline");
            String conclusion = firstNonBlank(str(run.get("conclusion")), str(run.get("status")), "pending").toUpperCase(Locale.ROOT);
            String branch = firstNonBlank(str(run.get("head_branch")), str(run.get("ref")));
            String url = firstNonBlank(str(run.get("html_url")), str(run.get("url")));
            boolean failed = conclusion.contains("FAIL") || conclusion.contains("ERROR");
            String ciStatus = failed ? "FAILED" : (conclusion.contains("SUCC") ? "PASSING" : "PENDING");

            return new ParsedGitEvent(
                    GitLinkType.CI_RUN,
                    "CI-" + runId,
                    name + " (" + ciStatus + ")",
                    url,
                    branch,
                    ciStatus,
                    "CI Bot",
                    ciStatus,
                    null,
                    failed ? RuleTriggerType.GIT_CI_FAILED : null,
                    List.of(branch, name, str(asMap(run.get("head_commit")).get("message")))
            );
        }

        // Branch created event
        if ("create".equals(lower) && "branch".equalsIgnoreCase(str(payload.get("ref_type")))) {
            String branch = str(payload.get("ref"));
            String sender = firstNonBlank(str(asMap(payload.get("sender")).get("login")), "Developer");
            return new ParsedGitEvent(
                    GitLinkType.BRANCH,
                    "BRANCH-" + branch,
                    branch,
                    null,
                    branch,
                    "ACTIVE",
                    sender,
                    null,
                    null,
                    RuleTriggerType.GIT_BRANCH_CREATED,
                    List.of(branch)
            );
        }

        // Default: Push / Commit event
        String ref = str(payload.get("ref"));
        String branch = ref.replaceFirst("^refs/heads/", "");
        Map<String, Object> headCommit = asMap(payload.get("head_commit"));
        String sha = firstNonBlank(str(headCommit.get("id")), str(payload.get("after")), UUID.randomUUID().toString().substring(0, 8));
        String shortSha = sha.length() > 7 ? sha.substring(0, 7) : sha;
        String message = firstNonBlank(str(headCommit.get("message")), "Push to " + branch);
        String url = str(headCommit.get("url"));
        String author = firstNonBlank(
                str(asMap(headCommit.get("author")).get("name")),
                str(asMap(payload.get("pusher")).get("name")),
                "Developer"
        );

        boolean isNewBranchPush = Boolean.TRUE.equals(payload.get("created"));
        return new ParsedGitEvent(
                GitLinkType.COMMIT,
                shortSha,
                message.split("\\R")[0],
                url,
                branch,
                "COMMITTED",
                author,
                null,
                null,
                isNewBranchPush ? RuleTriggerType.GIT_BRANCH_CREATED : null,
                List.of(branch, message)
        );
    }

    private boolean verifySignature(
            GitProvider provider,
            String secret,
            String rawPayload,
            String hubSignature256,
            String gitlabToken
    ) {
        if (secret == null || secret.isBlank()) {
            return false;
        }
        if (provider == GitProvider.GITLAB) {
            return gitlabToken != null && MessageDigest.isEqual(
                    secret.getBytes(StandardCharsets.UTF_8),
                    gitlabToken.getBytes(StandardCharsets.UTF_8)
            );
        }
        if (hubSignature256 == null || !hubSignature256.startsWith("sha256=")) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(rawPayload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder("sha256=");
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return MessageDigest.isEqual(
                    hex.toString().getBytes(StandardCharsets.UTF_8),
                    hubSignature256.getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception ex) {
            return false;
        }
    }

    private GitProvider parseProvider(String raw) {
        try {
            return GitProvider.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported Git provider: " + raw);
        }
    }

    private Map<String, Object> parseJson(String rawPayload) {
        try {
            return objectMapper.readValue(rawPayload, new TypeReference<>() {});
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON webhook payload");
        }
    }

    private String extractRepoFullName(GitProvider provider, Map<String, Object> payload) {
        Map<String, Object> repo = asMap(payload.get("repository"));
        if (provider == GitProvider.GITLAB) {
            Map<String, Object> project = asMap(payload.get("project"));
            return firstNonBlank(str(project.get("path_with_namespace")), str(repo.get("full_name")));
        }
        return firstNonBlank(str(repo.get("full_name")), str(repo.get("name")));
    }

    private String normalizeEventType(GitProvider provider, String eventHeader, Map<String, Object> payload) {
        if (eventHeader != null && !eventHeader.isBlank()) {
            return eventHeader.trim();
        }
        String kind = str(payload.get("object_kind"));
        if (!kind.isEmpty()) return kind;
        return "push";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object obj) {
        if (obj instanceof Map<?, ?> m) {
            return (Map<String, Object>) m;
        }
        return Map.of();
    }

    private String str(Object obj) {
        return obj == null ? "" : String.valueOf(obj).trim();
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }

    private record ParsedGitEvent(
            GitLinkType linkType,
            String externalId,
            String title,
            String url,
            String branchName,
            String status,
            String authorName,
            String ciStatus,
            String prReviewState,
            RuleTriggerType workflowTrigger,
            List<String> searchTexts
    ) {}
}
