package com.Santhosh1802.ProjectManagement.vibecoding.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.vibecoding.dto.VibeCodingDtos.*;
import com.Santhosh1802.ProjectManagement.vibecoding.entity.*;
import com.Santhosh1802.ProjectManagement.vibecoding.repository.AiAgentRunRepository;
import com.Santhosh1802.ProjectManagement.vibecoding.repository.ProjectAiConfigRepository;
import com.Santhosh1802.ProjectManagement.vibecoding.repository.TaskAiSpecRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class VibeCodingService {

    private final ProjectAiConfigRepository configRepository;
    private final TaskAiSpecRepository specRepository;
    private final AiAgentRunRepository runRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public VibeCodingService(
            ProjectAiConfigRepository configRepository,
            TaskAiSpecRepository specRepository,
            AiAgentRunRepository runRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            UserRepository userRepository
    ) {
        this.configRepository = configRepository;
        this.specRepository = specRepository;
        this.runRepository = runRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProjectAiConfigResponse getOrDefaultProjectConfig(UUID projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project not found"));
        ProjectAiConfig cfg = configRepository.findByProjectId(projectId)
                .orElseGet(() -> ProjectAiConfig.builder()
                        .workspace(project.getWorkspace())
                        .project(project)
                        .vibeCodingEnabled(false)
                        .primaryAgentTool(AiAgentTool.ANTIGRAVITY)
                        .defaultModel("gemini-2.5-pro")
                        .requireHumanReviewGate(true)
                        .requireVerificationPass(true)
                        .architectureContext("")
                        .codingConstraints("")
                        .verificationCommands("")
                        .build());
        return toConfigResponse(cfg);
    }

    @Transactional
    public ProjectAiConfigResponse updateProjectConfig(
            UUID projectId,
            UpdateProjectAiConfigRequest request,
            Authentication authentication
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project not found"));
        User actor = resolveCurrentUser(authentication);

        ProjectAiConfig cfg = configRepository.findByProjectId(projectId)
                .orElseGet(() -> ProjectAiConfig.builder()
                        .workspace(project.getWorkspace())
                        .project(project)
                        .build());

        cfg.setVibeCodingEnabled(request.vibeCodingEnabled());
        cfg.setPrimaryAgentTool(request.primaryAgentTool());
        cfg.setDefaultModel(request.defaultModel().trim());
        cfg.setRequireHumanReviewGate(request.requireHumanReviewGate());
        cfg.setRequireVerificationPass(request.requireVerificationPass());
        cfg.setMonthlyAiBudgetUsd(request.monthlyAiBudgetUsd());
        cfg.setArchitectureContext(request.architectureContext() != null ? request.architectureContext() : "");
        cfg.setCodingConstraints(request.codingConstraints() != null ? request.codingConstraints() : "");
        cfg.setVerificationCommands(request.verificationCommands() != null ? request.verificationCommands() : "");
        cfg.setUpdatedBy(actor);

        return toConfigResponse(configRepository.save(cfg));
    }

    @Transactional(readOnly = true)
    public ProjectAiAnalyticsResponse getProjectAnalytics(UUID projectId) {
        ProjectAiConfig cfg = configRepository.findByProjectId(projectId).orElse(null);

        long totalRuns = runRepository.countByProjectId(projectId);
        long passedRuns = runRepository.countByProjectIdAndVerificationStatus(projectId, AiVerificationStatus.PASSED);
        double passRate = totalRuns == 0 ? 0.0 : Math.round((passedRuns * 1000.0) / totalRuns) / 10.0;
        long totalTokens = runRepository.sumTokensUsedByProjectId(projectId);
        BigDecimal totalCost = runRepository.sumEstimatedCostByProjectId(projectId);
        if (totalCost == null) totalCost = BigDecimal.ZERO;

        BigDecimal budget = cfg != null ? cfg.getMonthlyAiBudgetUsd() : null;
        Double budgetPct = null;
        if (budget != null && budget.compareTo(BigDecimal.ZERO) > 0) {
            budgetPct = totalCost.multiply(BigDecimal.valueOf(100))
                    .divide(budget, 1, RoundingMode.HALF_UP)
                    .doubleValue();
        }

        long verifiedTasks = specRepository.countByProjectIdAndReviewGateStatus(
                projectId, AiReviewGateStatus.HUMAN_VERIFIED);
        long needsReviewTasks = specRepository.countByProjectIdAndReviewGateStatus(
                projectId, AiReviewGateStatus.NEEDS_REVIEW)
                + specRepository.countByProjectIdAndReviewGateStatus(
                projectId, AiReviewGateStatus.AI_GENERATED);

        return new ProjectAiAnalyticsResponse(
                projectId,
                cfg != null && cfg.isVibeCodingEnabled(),
                totalRuns,
                passedRuns,
                passRate,
                totalTokens,
                totalCost,
                budget,
                budgetPct,
                verifiedTasks,
                needsReviewTasks
        );
    }

    @Transactional(readOnly = true)
    public TaskAiSpecResponse getOrDefaultTaskSpec(UUID taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found"));
        TaskAiSpec spec = specRepository.findByTaskId(taskId)
                .orElseGet(() -> TaskAiSpec.builder()
                        .workspace(task.getProject().getWorkspace())
                        .project(task.getProject())
                        .task(task)
                        .promptBrief("")
                        .acceptanceCriteria("")
                        .targetFiles("")
                        .reviewGateStatus(AiReviewGateStatus.NOT_STARTED)
                        .build());
        return toSpecResponse(spec);
    }

    @Transactional
    public TaskAiSpecResponse updateTaskSpec(UUID taskId, UpdateTaskAiSpecRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found"));

        TaskAiSpec spec = specRepository.findByTaskId(taskId)
                .orElseGet(() -> TaskAiSpec.builder()
                        .workspace(task.getProject().getWorkspace())
                        .project(task.getProject())
                        .task(task)
                        .build());

        spec.setPromptBrief(request.promptBrief() != null ? request.promptBrief() : "");
        spec.setAcceptanceCriteria(request.acceptanceCriteria() != null ? request.acceptanceCriteria() : "");
        spec.setTargetFiles(request.targetFiles() != null ? request.targetFiles() : "");
        return toSpecResponse(specRepository.save(spec));
    }

    @Transactional
    public TaskAiSpecResponse updateReviewGate(
            UUID taskId,
            UpdateReviewGateRequest request,
            Authentication authentication
    ) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found"));
        User actor = resolveCurrentUser(authentication);

        TaskAiSpec spec = specRepository.findByTaskId(taskId)
                .orElseGet(() -> TaskAiSpec.builder()
                        .workspace(task.getProject().getWorkspace())
                        .project(task.getProject())
                        .task(task)
                        .build());

        spec.setReviewGateStatus(request.reviewGateStatus());
        if (request.reviewGateStatus() == AiReviewGateStatus.HUMAN_VERIFIED) {
            spec.setVerifiedBy(actor);
            spec.setVerifiedAt(Instant.now());
        } else {
            spec.setVerifiedBy(null);
            spec.setVerifiedAt(null);
        }

        return toSpecResponse(specRepository.save(spec));
    }

    @Transactional(readOnly = true)
    public GeneratedAgentPromptBundleResponse generatePromptBundle(UUID taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found"));
        Project project = task.getProject();
        ProjectAiConfig cfg = configRepository.findByProjectId(project.getId()).orElse(null);
        TaskAiSpec spec = specRepository.findByTaskId(taskId).orElse(null);

        String taskKey = "TASK-" + task.getId().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        AiAgentTool tool = cfg != null ? cfg.getPrimaryAgentTool() : AiAgentTool.ANTIGRAVITY;
        String model = cfg != null ? cfg.getDefaultModel() : "gemini-2.5-pro";

        StringBuilder md = new StringBuilder();
        md.append("# ").append(taskKey).append(": ").append(task.getTitle()).append("\n\n");
        md.append("**Project:** ").append(project.getName()).append("\n");
        md.append("**Priority:** ").append(task.getTaskPriority()).append(" | **Status:** ").append(task.getTaskStatus()).append("\n\n");

        if (task.getDescription() != null && !task.getDescription().isBlank()) {
            md.append("## Task Description\n").append(task.getDescription().trim()).append("\n\n");
        }
        if (spec != null && !spec.getPromptBrief().isBlank()) {
            md.append("## Prompt Brief\n").append(spec.getPromptBrief().trim()).append("\n\n");
        }
        if (spec != null && !spec.getAcceptanceCriteria().isBlank()) {
            md.append("## Acceptance Criteria\n").append(spec.getAcceptanceCriteria().trim()).append("\n\n");
        }
        if (spec != null && !spec.getTargetFiles().isBlank()) {
            md.append("## Target Files / Scope\n").append(spec.getTargetFiles().trim()).append("\n\n");
        }
        if (cfg != null && !cfg.getArchitectureContext().isBlank()) {
            md.append("## Architecture Context\n").append(cfg.getArchitectureContext().trim()).append("\n\n");
        }
        if (cfg != null && !cfg.getCodingConstraints().isBlank()) {
            md.append("## Engineering Constraints\n").append(cfg.getCodingConstraints().trim()).append("\n\n");
        }
        if (cfg != null && !cfg.getVerificationCommands().isBlank()) {
            md.append("## Verification Commands\n```bash\n").append(cfg.getVerificationCommands().trim()).append("\n```\n");
        }

        return new GeneratedAgentPromptBundleResponse(taskKey, tool, model, md.toString().trim());
    }

    @Transactional(readOnly = true)
    public List<AiAgentRunResponse> listTaskRuns(UUID taskId) {
        return runRepository.findByTaskIdOrderByCreatedAtDesc(taskId)
                .stream()
                .map(this::toRunResponse)
                .toList();
    }

    @Transactional
    public AiAgentRunResponse logAgentRun(
            UUID taskId,
            CreateAiAgentRunRequest request,
            Authentication authentication
    ) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found"));
        User actor = resolveCurrentUser(authentication);

        AiAgentRun run = AiAgentRun.builder()
                .workspace(task.getProject().getWorkspace())
                .project(task.getProject())
                .task(task)
                .triggeredBy(actor)
                .agentTool(request.agentTool())
                .modelName(request.modelName().trim())
                .promptSummary(request.promptSummary().trim())
                .filesChangedCount(request.filesChangedCount())
                .tokensUsed(request.tokensUsed())
                .estimatedCostUsd(request.estimatedCostUsd() != null ? request.estimatedCostUsd() : BigDecimal.ZERO)
                .verificationStatus(request.verificationStatus())
                .linkedPrUrl(request.linkedPrUrl() != null && !request.linkedPrUrl().isBlank()
                        ? request.linkedPrUrl().trim()
                        : null)
                .notes(request.notes())
                .build();

        AiAgentRun saved = runRepository.save(run);

        // Automatically advance task AI review gate to NEEDS_REVIEW when an agent run is logged
        TaskAiSpec spec = specRepository.findByTaskId(taskId)
                .orElseGet(() -> TaskAiSpec.builder()
                        .workspace(task.getProject().getWorkspace())
                        .project(task.getProject())
                        .task(task)
                        .build());
        if (spec.getReviewGateStatus() == AiReviewGateStatus.NOT_STARTED
                || spec.getReviewGateStatus() == AiReviewGateStatus.CHANGES_REQUESTED) {
            spec.setReviewGateStatus(AiReviewGateStatus.NEEDS_REVIEW);
            specRepository.save(spec);
        }

        return toRunResponse(saved);
    }

    @Transactional
    public void deleteAgentRun(UUID taskId, UUID runId) {
        AiAgentRun run = runRepository.findByIdAndTaskId(runId, taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "AI agent run not found"));
        runRepository.delete(run);
    }

    private User resolveCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
    }

    private String formatUserName(User user) {
        if (user == null) return null;
        String full = ((user.getFirstName() != null ? user.getFirstName() : "") + " "
                + (user.getLastName() != null ? user.getLastName() : "")).trim();
        return full.isEmpty() ? user.getEmail() : full;
    }

    private ProjectAiConfigResponse toConfigResponse(ProjectAiConfig c) {
        return new ProjectAiConfigResponse(
                c.getId(),
                c.getProject().getId(),
                c.isVibeCodingEnabled(),
                c.getPrimaryAgentTool(),
                c.getDefaultModel(),
                c.isRequireHumanReviewGate(),
                c.isRequireVerificationPass(),
                c.getMonthlyAiBudgetUsd(),
                c.getArchitectureContext(),
                c.getCodingConstraints(),
                c.getVerificationCommands(),
                c.getUpdatedAt()
        );
    }

    private TaskAiSpecResponse toSpecResponse(TaskAiSpec s) {
        return new TaskAiSpecResponse(
                s.getId(),
                s.getTask().getId(),
                s.getProject().getId(),
                s.getPromptBrief(),
                s.getAcceptanceCriteria(),
                s.getTargetFiles(),
                s.getReviewGateStatus(),
                formatUserName(s.getVerifiedBy()),
                s.getVerifiedAt(),
                s.getUpdatedAt()
        );
    }

    private AiAgentRunResponse toRunResponse(AiAgentRun r) {
        return new AiAgentRunResponse(
                r.getId(),
                r.getTask().getId(),
                r.getProject().getId(),
                formatUserName(r.getTriggeredBy()),
                r.getAgentTool(),
                r.getModelName(),
                r.getPromptSummary(),
                r.getFilesChangedCount(),
                r.getTokensUsed(),
                r.getEstimatedCostUsd(),
                r.getVerificationStatus(),
                r.getLinkedPrUrl(),
                r.getNotes(),
                r.getCreatedAt()
        );
    }
}
