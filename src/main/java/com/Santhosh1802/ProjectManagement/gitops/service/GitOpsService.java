package com.Santhosh1802.ProjectManagement.gitops.service;

import com.Santhosh1802.ProjectManagement.gitops.dto.*;
import com.Santhosh1802.ProjectManagement.gitops.entity.GitLinkType;
import com.Santhosh1802.ProjectManagement.gitops.entity.GitProvider;
import com.Santhosh1802.ProjectManagement.gitops.entity.ProjectGitRepository;
import com.Santhosh1802.ProjectManagement.gitops.entity.TaskGitLink;
import com.Santhosh1802.ProjectManagement.gitops.repository.ProjectGitRepositoryRepository;
import com.Santhosh1802.ProjectManagement.gitops.repository.TaskGitLinkRepository;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class GitOpsService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Value("${app.backend.public-url:http://localhost:8080}")
    private String publicBackendUrl;

    private final ProjectGitRepositoryRepository repoRepository;
    private final TaskGitLinkRepository linkRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public GitOpsService(
            ProjectGitRepositoryRepository repoRepository,
            TaskGitLinkRepository linkRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            UserRepository userRepository
    ) {
        this.repoRepository = repoRepository;
        this.linkRepository = linkRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<GitRepositoryResponse> listProjectRepositories(UUID projectId) {
        return repoRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(r -> toRepoResponse(r, false))
                .toList();
    }

    @Transactional
    public GitRepositoryResponse connectRepository(
            UUID projectId,
            CreateGitRepositoryRequest request,
            Authentication authentication
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project not found"));
        User actor = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        String secret = generateWebhookSecret();
        String defaultBranch = (request.defaultBranch() == null || request.defaultBranch().isBlank())
                ? "main"
                : request.defaultBranch().trim();

        ProjectGitRepository repo = ProjectGitRepository.builder()
                .workspace(project.getWorkspace())
                .project(project)
                .provider(request.provider())
                .repoFullName(request.repoFullName().trim())
                .repoUrl(request.repoUrl().trim())
                .defaultBranch(defaultBranch)
                .webhookSecret(secret)
                .isActive(true)
                .createdBy(actor)
                .build();

        ProjectGitRepository saved = repoRepository.save(repo);
        return toRepoResponse(saved, true);
    }

    @Transactional
    public GitRepositoryResponse rotateWebhookSecret(UUID projectId, UUID repositoryId) {
        ProjectGitRepository repo = repoRepository.findByIdAndProjectId(repositoryId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Git repository not found"));
        repo.setWebhookSecret(generateWebhookSecret());
        ProjectGitRepository saved = repoRepository.save(repo);
        return toRepoResponse(saved, true);
    }

    @Transactional
    public void deleteRepository(UUID projectId, UUID repositoryId) {
        ProjectGitRepository repo = repoRepository.findByIdAndProjectId(repositoryId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Git repository not found"));
        repoRepository.delete(repo);
    }

    @Transactional(readOnly = true)
    public List<TaskGitLinkResponse> listTaskGitLinks(UUID taskId) {
        return linkRepository.findByTaskIdOrderByUpdatedAtDesc(taskId)
                .stream()
                .map(this::toLinkResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskBranchSuggestionResponse getBranchSuggestion(UUID taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found"));

        String shortHex = task.getId().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        String taskKey = "TASK-" + shortHex;
        String slug = slugify(task.getTitle());
        String branchName = "feat/" + taskKey.toLowerCase(Locale.ROOT) + "-" + slug;

        List<ProjectGitRepository> repos = repoRepository.findByProjectIdOrderByCreatedAtDesc(task.getProject().getId());
        String baseBranch = repos.isEmpty() ? "main" : repos.get(0).getDefaultBranch();

        String checkoutCommand = "git fetch origin " + baseBranch + " && git checkout -b " + branchName + " origin/" + baseBranch;
        return new TaskBranchSuggestionResponse(taskKey, branchName, checkoutCommand, baseBranch);
    }

    @Transactional
    public TaskGitLinkResponse addManualGitLink(
            UUID taskId,
            CreateManualGitLinkRequest request,
            Authentication authentication
    ) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found"));
        User actor = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        ProjectGitRepository repo = null;
        if (request.repositoryId() != null) {
            repo = repoRepository.findByIdAndProjectId(request.repositoryId(), task.getProject().getId())
                    .orElse(null);
        }

        TaskGitLink link = linkRepository
                .findByTaskIdAndLinkTypeAndExternalId(taskId, request.linkType(), request.externalId().trim())
                .orElseGet(() -> TaskGitLink.builder()
                        .workspace(task.getProject().getWorkspace())
                        .project(task.getProject())
                        .task(task)
                        .provider(request.provider())
                        .linkType(request.linkType())
                        .externalId(request.externalId().trim())
                        .build());

        link.setRepository(repo);
        link.setTitle(request.title().trim());
        link.setUrl(request.url() != null ? request.url().trim() : null);
        link.setBranchName(request.branchName() != null ? request.branchName().trim() : null);
        link.setStatus(request.status() != null && !request.status().isBlank()
                ? request.status().trim().toUpperCase(Locale.ROOT)
                : defaultStatusFor(request.linkType()));
        link.setCiStatus(request.ciStatus() != null && !request.ciStatus().isBlank()
                ? request.ciStatus().trim().toUpperCase(Locale.ROOT)
                : null);
        link.setPrReviewState(request.prReviewState() != null && !request.prReviewState().isBlank()
                ? request.prReviewState().trim().toUpperCase(Locale.ROOT)
                : null);
        link.setAuthorName(formatUserName(actor));
        link.setAuthorAvatarUrl(actor.getProfileImageUrl());

        return toLinkResponse(linkRepository.save(link));
    }

    @Transactional
    public void deleteTaskGitLink(UUID taskId, UUID linkId) {
        TaskGitLink link = linkRepository.findByIdAndTaskId(linkId, taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Git link not found"));
        linkRepository.delete(link);
    }

    private String defaultStatusFor(GitLinkType type) {
        return switch (type) {
            case BRANCH -> "ACTIVE";
            case COMMIT -> "COMMITTED";
            case PULL_REQUEST -> "OPEN";
            case CI_RUN -> "PENDING";
        };
    }

    private String slugify(String title) {
        if (title == null || title.isBlank()) {
            return "work";
        }
        String slug = title.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > 42) {
            slug = slug.substring(0, 42).replaceAll("-+$", "");
        }
        return slug.isBlank() ? "work" : slug;
    }

    private String generateWebhookSecret() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return "ghwh_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String maskSecret(String secret) {
        if (secret == null || secret.length() <= 8) {
            return "••••••••";
        }
        return secret.substring(0, 6) + "••••••••" + secret.substring(secret.length() - 4);
    }

    private String formatUserName(User user) {
        String full = ((user.getFirstName() != null ? user.getFirstName() : "") + " "
                + (user.getLastName() != null ? user.getLastName() : "")).trim();
        return full.isEmpty() ? user.getEmail() : full;
    }

    private GitRepositoryResponse toRepoResponse(ProjectGitRepository r, boolean includePlainSecret) {
        String baseUrl = publicBackendUrl != null ? publicBackendUrl.replaceAll("/+$", "") : "";
        String webhookUrl = baseUrl + "/api/webhooks/git/" + r.getProvider().name().toLowerCase(Locale.ROOT);
        return new GitRepositoryResponse(
                r.getId(),
                r.getProject().getId(),
                r.getProvider(),
                r.getRepoFullName(),
                r.getRepoUrl(),
                r.getDefaultBranch(),
                r.isActive(),
                webhookUrl,
                maskSecret(r.getWebhookSecret()),
                includePlainSecret ? r.getWebhookSecret() : null,
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }

    private TaskGitLinkResponse toLinkResponse(TaskGitLink l) {
        return new TaskGitLinkResponse(
                l.getId(),
                l.getTask().getId(),
                l.getProject().getId(),
                l.getRepository() != null ? l.getRepository().getId() : null,
                l.getRepository() != null ? l.getRepository().getRepoFullName() : null,
                l.getProvider(),
                l.getLinkType(),
                l.getExternalId(),
                l.getTitle(),
                l.getUrl(),
                l.getBranchName(),
                l.getStatus(),
                l.getAuthorName(),
                l.getAuthorAvatarUrl(),
                l.getCiStatus(),
                l.getPrReviewState(),
                l.getCreatedAt(),
                l.getUpdatedAt()
        );
    }
}
