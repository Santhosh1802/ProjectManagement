package com.Santhosh1802.ProjectManagement.projects.phase.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.phase.dto.request.CreatePhaseRequest;
import com.Santhosh1802.ProjectManagement.projects.phase.dto.request.ReorderPhasesRequest;
import com.Santhosh1802.ProjectManagement.projects.phase.dto.request.UpdatePhaseRequest;
import com.Santhosh1802.ProjectManagement.projects.phase.dto.response.ProjectPhaseResponse;
import com.Santhosh1802.ProjectManagement.projects.phase.entity.PhaseStatus;
import com.Santhosh1802.ProjectManagement.projects.phase.entity.ProjectPhase;
import com.Santhosh1802.ProjectManagement.projects.phase.repository.ProjectPhaseRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ProjectPhaseService {

    private static final String DEFAULT_COLOR = "#6366f1";

    private final ProjectPhaseRepository projectPhaseRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public ProjectPhaseService(
            ProjectPhaseRepository projectPhaseRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            UserRepository userRepository
    ) {
        this.projectPhaseRepository = projectPhaseRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    public List<ProjectPhaseResponse> listPhases(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException("Project of id : " + projectId + " not found");
        }
        List<ProjectPhase> phases = projectPhaseRepository
                .findByProjectIdOrderBySortOrderAscStartDateAscCreatedAtAsc(projectId);
        return toResponseList(phases);
    }

    @Transactional
    public ProjectPhaseResponse createPhase(
            UUID projectId,
            CreatePhaseRequest request,
            Authentication authentication
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project of id : " + projectId + " not found"));

        User creator = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        validatePhaseDates(request.getStartDate(), request.getEndDate());

        int nextSortOrder = projectPhaseRepository.findMaxSortOrderByProjectId(projectId) + 1;

        ProjectPhase phase = new ProjectPhase();
        phase.setProject(project);
        phase.setName(request.getName().trim());
        phase.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        phase.setStatus(request.getStatus() != null ? request.getStatus() : PhaseStatus.PLANNED);
        phase.setColor(request.getColor() != null && !request.getColor().isBlank()
                ? request.getColor().trim()
                : DEFAULT_COLOR);
        phase.setStartDate(request.getStartDate());
        phase.setEndDate(request.getEndDate());
        phase.setSortOrder(nextSortOrder);
        phase.setCreatedById(creator.getId());

        ProjectPhase saved = projectPhaseRepository.save(phase);
        return toResponse(saved, 0L, 0L);
    }

    @Transactional
    public ProjectPhaseResponse updatePhase(
            UUID projectId,
            UUID phaseId,
            UpdatePhaseRequest request
    ) {
        ProjectPhase phase = projectPhaseRepository.findByIdAndProjectId(phaseId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Phase of id : " + phaseId + " not found in project " + projectId));

        if (request.getName() != null) {
            String trimmed = request.getName().trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("Phase name cannot be empty");
            }
            phase.setName(trimmed);
        }

        if (request.getDescription() != null) {
            String trimmedDesc = request.getDescription().trim();
            phase.setDescription(trimmedDesc.isEmpty() ? null : trimmedDesc);
        }

        if (request.getStatus() != null) {
            phase.setStatus(request.getStatus());
        }

        if (request.getColor() != null && !request.getColor().isBlank()) {
            phase.setColor(request.getColor().trim());
        }

        if (Boolean.TRUE.equals(request.getClearStartDate())) {
            phase.setStartDate(null);
        } else if (request.getStartDate() != null) {
            phase.setStartDate(request.getStartDate());
        }

        if (Boolean.TRUE.equals(request.getClearEndDate())) {
            phase.setEndDate(null);
        } else if (request.getEndDate() != null) {
            phase.setEndDate(request.getEndDate());
        }

        if (request.getSortOrder() != null) {
            phase.setSortOrder(request.getSortOrder());
        }

        validatePhaseDates(phase.getStartDate(), phase.getEndDate());

        ProjectPhase saved = projectPhaseRepository.save(phase);
        Map<UUID, long[]> countsMap = loadPhaseTaskCounts(List.of(saved.getId()));
        long[] counts = countsMap.getOrDefault(saved.getId(), new long[]{0L, 0L});
        return toResponse(saved, counts[0], counts[1]);
    }

    @Transactional
    public List<ProjectPhaseResponse> reorderPhases(UUID projectId, ReorderPhasesRequest request) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException("Project of id : " + projectId + " not found");
        }

        List<ProjectPhase> existing = projectPhaseRepository
                .findByProjectIdOrderBySortOrderAscStartDateAscCreatedAtAsc(projectId);
        Map<UUID, ProjectPhase> byId = new LinkedHashMap<>();
        for (ProjectPhase phase : existing) {
            byId.put(phase.getId(), phase);
        }

        int order = 0;
        Set<UUID> seen = new HashSet<>();
        List<ProjectPhase> updated = new ArrayList<>();

        for (UUID requestedId : request.getPhaseIds()) {
            if (requestedId != null && byId.containsKey(requestedId) && seen.add(requestedId)) {
                ProjectPhase phase = byId.get(requestedId);
                phase.setSortOrder(order++);
                updated.add(phase);
            }
        }

        for (ProjectPhase phase : existing) {
            if (!seen.contains(phase.getId())) {
                phase.setSortOrder(order++);
                updated.add(phase);
            }
        }

        projectPhaseRepository.saveAll(updated);
        return listPhases(projectId);
    }

    @Transactional
    public void deletePhase(UUID projectId, UUID phaseId) {
        ProjectPhase phase = projectPhaseRepository.findByIdAndProjectId(phaseId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Phase of id : " + phaseId + " not found in project " + projectId));

        projectPhaseRepository.clearTasksPhase(phaseId);
        projectPhaseRepository.delete(phase);
    }

    private void validatePhaseDates(Instant startDate, Instant endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Phase start date cannot be after end date");
        }
    }

    private List<ProjectPhaseResponse> toResponseList(List<ProjectPhase> phases) {
        if (phases.isEmpty()) {
            return List.of();
        }
        List<UUID> phaseIds = phases.stream()
                .map(ProjectPhase::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<UUID, long[]> countsMap = loadPhaseTaskCounts(phaseIds);

        return phases.stream()
                .map(phase -> {
                    long[] counts = countsMap.getOrDefault(phase.getId(), new long[]{0L, 0L});
                    return toResponse(phase, counts[0], counts[1]);
                })
                .toList();
    }

    private Map<UUID, long[]> loadPhaseTaskCounts(List<UUID> phaseIds) {
        Map<UUID, long[]> summaryMap = new HashMap<>();
        if (phaseIds == null || phaseIds.isEmpty()) {
            return summaryMap;
        }
        List<Object[]> rows = taskRepository.summarizeByPhaseIds(phaseIds);
        if (rows != null) {
            for (Object[] row : rows) {
                if (row != null && row.length >= 3 && row[0] instanceof UUID pid) {
                    long total = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                    long completed = row[2] != null ? ((Number) row[2]).longValue() : 0L;
                    summaryMap.put(pid, new long[]{total, completed});
                }
            }
        }
        return summaryMap;
    }

    private ProjectPhaseResponse toResponse(ProjectPhase phase, long taskCount, long completedTaskCount) {
        return new ProjectPhaseResponse(
                phase.getId(),
                phase.getProject() != null ? phase.getProject().getId() : null,
                phase.getName(),
                phase.getDescription(),
                phase.getStatus(),
                phase.getColor(),
                phase.getStartDate(),
                phase.getEndDate(),
                phase.getSortOrder(),
                phase.getCreatedById(),
                taskCount,
                completedTaskCount,
                phase.getCreatedAt(),
                phase.getUpdatedAt()
        );
    }
}
