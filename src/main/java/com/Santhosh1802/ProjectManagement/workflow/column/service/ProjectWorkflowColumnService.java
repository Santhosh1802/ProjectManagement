package com.Santhosh1802.ProjectManagement.workflow.column.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.ApplyWorkflowTemplateRequest;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.CreateWorkflowColumnRequest;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.ReorderWorkflowColumnsRequest;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.UpdateWorkflowColumnRequest;
import com.Santhosh1802.ProjectManagement.workflow.column.dto.WorkflowColumnResponse;
import com.Santhosh1802.ProjectManagement.workflow.column.entity.ProjectWorkflowColumn;
import com.Santhosh1802.ProjectManagement.workflow.column.entity.WorkflowTemplateType;
import com.Santhosh1802.ProjectManagement.workflow.column.repository.ProjectWorkflowColumnRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Transactional
public class ProjectWorkflowColumnService {

    private static final int MAX_ACTIVE_COLUMNS = 20;
    private static final String DEFAULT_COLOR = "#64748b";

    private final ConcurrentHashMap<UUID, Object> initLocks = new ConcurrentHashMap<>();

    private final ProjectWorkflowColumnRepository columnRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public ProjectWorkflowColumnService(
            ProjectWorkflowColumnRepository columnRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            UserRepository userRepository
    ) {
        this.columnRepository = columnRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
    }

    private record ColumnSeed(
            String name,
            String description,
            TaskStatus statusCategory,
            String color,
            Integer wipLimit,
            boolean enforceWipLimit,
            boolean systemDefault
    ) {}

    public List<WorkflowColumnResponse> listColumns(UUID projectId, boolean includeArchived) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project of id : " + projectId + " not found"));

        ensureDefaultColumnsInitialized(project, null);

        List<ProjectWorkflowColumn> columns = includeArchived
                ? columnRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId)
                : columnRepository.findByProjectIdAndArchivedFalseOrderBySortOrderAscCreatedAtAsc(projectId);

        return toResponseList(projectId, columns);
    }

    public WorkflowColumnResponse createColumn(
            UUID projectId,
            CreateWorkflowColumnRequest request,
            Authentication authentication
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project of id : " + projectId + " not found"));

        UUID creatorId = resolveCreatorId(authentication, project);
        ensureDefaultColumnsInitialized(project, creatorId);

        List<ProjectWorkflowColumn> allColumns =
                columnRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId);
        List<ProjectWorkflowColumn> activeColumns = allColumns.stream()
                .filter(c -> !c.isArchived())
                .toList();

        if (activeColumns.size() >= MAX_ACTIVE_COLUMNS) {
            throw new IllegalArgumentException(
                    "Maximum of " + MAX_ACTIVE_COLUMNS + " active workflow columns allowed per project"
            );
        }

        String trimmedName = request.getName().trim();
        validateUniqueActiveName(activeColumns, trimmedName, null);

        TaskStatus category = request.getStatusCategory();
        String color = sanitizeColor(request.getColor(), defaultColorForCategory(category));

        // Insert intelligently right after the last active column of the same status category (if present)
        int insertIndex = activeColumns.size();
        for (int i = activeColumns.size() - 1; i >= 0; i--) {
            if (activeColumns.get(i).getStatusCategory() == category) {
                insertIndex = i + 1;
                break;
            }
        }

        ProjectWorkflowColumn newCol = ProjectWorkflowColumn.builder()
                .project(project)
                .name(trimmedName)
                .description(trimToNull(request.getDescription()))
                .statusCategory(category)
                .color(color)
                .wipLimit(request.getWipLimit())
                .enforceWipLimit(Boolean.TRUE.equals(request.getEnforceWipLimit()) && request.getWipLimit() != null)
                .archived(false)
                .systemDefault(false)
                .sortOrder(insertIndex)
                .createdById(creatorId)
                .build();

        List<ProjectWorkflowColumn> reorderedActive = new ArrayList<>(activeColumns);
        reorderedActive.add(insertIndex, newCol);
        int order = 0;
        for (ProjectWorkflowColumn col : reorderedActive) {
            col.setSortOrder(order++);
        }
        for (ProjectWorkflowColumn col : allColumns) {
            if (col.isArchived()) {
                col.setSortOrder(order++);
            }
        }

        columnRepository.saveAll(reorderedActive);
        ProjectWorkflowColumn saved = columnRepository.saveAndFlush(newCol);
        return toResponse(saved, 0L);
    }

    public WorkflowColumnResponse updateColumn(
            UUID projectId,
            UUID columnId,
            UpdateWorkflowColumnRequest request
    ) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException("Project of id : " + projectId + " not found");
        }

        ProjectWorkflowColumn column = columnRepository.findByIdAndProjectId(columnId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Workflow column of id : " + columnId + " not found in project " + projectId
                ));

        List<ProjectWorkflowColumn> activeColumns =
                columnRepository.findByProjectIdAndArchivedFalseOrderBySortOrderAscCreatedAtAsc(projectId);

        if (request.getName() != null) {
            String trimmed = request.getName().trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("Column name cannot be empty");
            }
            if (!Boolean.TRUE.equals(request.getArchived()) && (!column.isArchived() || Boolean.FALSE.equals(request.getArchived()))) {
                validateUniqueActiveName(activeColumns, trimmed, column.getId());
            }
            column.setName(trimmed);
        }

        if (Boolean.TRUE.equals(request.getClearDescription())) {
            column.setDescription(null);
        } else if (request.getDescription() != null) {
            column.setDescription(trimToNull(request.getDescription()));
        }

        if (request.getColor() != null && !request.getColor().isBlank()) {
            column.setColor(sanitizeColor(request.getColor(), column.getColor()));
        }

        if (Boolean.TRUE.equals(request.getClearWipLimit())) {
            column.setWipLimit(null);
            column.setEnforceWipLimit(false);
        } else if (request.getWipLimit() != null) {
            column.setWipLimit(request.getWipLimit());
        }

        if (request.getEnforceWipLimit() != null) {
            column.setEnforceWipLimit(column.getWipLimit() != null && request.getEnforceWipLimit());
        }

        if (request.getSortOrder() != null) {
            column.setSortOrder(request.getSortOrder());
        }

        if (request.getStatusCategory() != null && request.getStatusCategory() != column.getStatusCategory()) {
            column.setStatusCategory(request.getStatusCategory());
            taskRepository.syncColumnTasksStatus(column.getId(), request.getStatusCategory());
        }

        if (request.getArchived() != null && request.getArchived() != column.isArchived()) {
            if (request.getArchived()) {
                // Archiving active column
                long otherActiveCount = activeColumns.stream()
                        .filter(c -> !c.getId().equals(column.getId()))
                        .count();
                if (otherActiveCount < 1) {
                    throw new IllegalArgumentException("Cannot archive the last active column on the board");
                }

                long taskCount = taskRepository.countByWorkflowColumnId(column.getId());
                if (taskCount > 0) {
                    ProjectWorkflowColumn fallback = resolveFallbackColumn(
                            projectId,
                            column,
                            request.getFallbackColumnId(),
                            activeColumns,
                            taskCount,
                            "archiving"
                    );
                    taskRepository.reassignColumnTasks(
                            column.getId(),
                            fallback,
                            fallback.getStatusCategory()
                    );
                }
                column.setArchived(true);
            } else {
                // Unarchiving column
                if (activeColumns.size() >= MAX_ACTIVE_COLUMNS) {
                    throw new IllegalArgumentException(
                            "Maximum of " + MAX_ACTIVE_COLUMNS + " active workflow columns allowed per project"
                    );
                }
                validateUniqueActiveName(activeColumns, column.getName(), column.getId());
                column.setArchived(false);
                column.setSortOrder(columnRepository.findMaxSortOrderByProjectId(projectId) + 1);
            }
        }

        ProjectWorkflowColumn saved = columnRepository.saveAndFlush(column);
        long currentCount = saved.isArchived() ? 0L : taskRepository.countByWorkflowColumnId(saved.getId());
        return toResponse(saved, currentCount);
    }

    public List<WorkflowColumnResponse> reorderColumns(
            UUID projectId,
            ReorderWorkflowColumnsRequest request
    ) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException("Project of id : " + projectId + " not found");
        }

        List<ProjectWorkflowColumn> existing =
                columnRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId);
        Map<UUID, ProjectWorkflowColumn> byId = new LinkedHashMap<>();
        for (ProjectWorkflowColumn col : existing) {
            byId.put(col.getId(), col);
        }

        int order = 0;
        Set<UUID> seen = new HashSet<>();
        List<ProjectWorkflowColumn> updated = new ArrayList<>();

        for (UUID requestedId : request.getColumnIds()) {
            if (requestedId != null && byId.containsKey(requestedId) && seen.add(requestedId)) {
                ProjectWorkflowColumn col = byId.get(requestedId);
                col.setSortOrder(order++);
                updated.add(col);
            }
        }

        for (ProjectWorkflowColumn col : existing) {
            if (!seen.contains(col.getId())) {
                col.setSortOrder(order++);
                updated.add(col);
            }
        }

        columnRepository.saveAllAndFlush(updated);
        return listColumns(projectId, false);
    }

    public List<WorkflowColumnResponse> applyTemplate(
            UUID projectId,
            ApplyWorkflowTemplateRequest request,
            Authentication authentication
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project of id : " + projectId + " not found"));

        UUID creatorId = resolveCreatorId(authentication, project);
        List<ColumnSeed> seeds = buildTemplateSeeds(request.getTemplate());

        List<ProjectWorkflowColumn> oldColumns =
                columnRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId);

        List<ProjectWorkflowColumn> newColumns = new ArrayList<>();
        int order = 0;
        for (ColumnSeed seed : seeds) {
            newColumns.add(ProjectWorkflowColumn.builder()
                    .project(project)
                    .name(seed.name())
                    .description(seed.description())
                    .statusCategory(seed.statusCategory())
                    .color(seed.color())
                    .wipLimit(seed.wipLimit())
                    .enforceWipLimit(seed.enforceWipLimit())
                    .archived(false)
                    .systemDefault(seed.systemDefault())
                    .sortOrder(order++)
                    .createdById(creatorId)
                    .build());
        }

        List<ProjectWorkflowColumn> savedNew = columnRepository.saveAllAndFlush(newColumns);

        Map<TaskStatus, ProjectWorkflowColumn> primaryByCategory = new EnumMap<>(TaskStatus.class);
        for (ProjectWorkflowColumn col : savedNew) {
            primaryByCategory.putIfAbsent(col.getStatusCategory(), col);
        }
        ProjectWorkflowColumn defaultFallback = savedNew.get(0);

        // Migrate tasks from old columns to the matching status category in the new template
        for (ProjectWorkflowColumn oldCol : oldColumns) {
            ProjectWorkflowColumn target = primaryByCategory.getOrDefault(oldCol.getStatusCategory(), defaultFallback);
            taskRepository.reassignColumnTasks(oldCol.getId(), target, target.getStatusCategory());
        }

        // Also backfill any unmapped tasks in the project
        for (Map.Entry<TaskStatus, ProjectWorkflowColumn> entry : primaryByCategory.entrySet()) {
            taskRepository.backfillTasksForStatus(projectId, entry.getKey(), entry.getValue());
        }

        if (!oldColumns.isEmpty()) {
            columnRepository.deleteAll(oldColumns);
            columnRepository.flush();
        }

        return toResponseList(projectId, savedNew);
    }

    public void deleteColumn(UUID projectId, UUID columnId, UUID fallbackColumnId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException("Project of id : " + projectId + " not found");
        }

        ProjectWorkflowColumn column = columnRepository.findByIdAndProjectId(columnId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Workflow column of id : " + columnId + " not found in project " + projectId
                ));

        List<ProjectWorkflowColumn> activeColumns =
                columnRepository.findByProjectIdAndArchivedFalseOrderBySortOrderAscCreatedAtAsc(projectId);

        if (!column.isArchived()) {
            long otherActive = activeColumns.stream()
                    .filter(c -> !c.getId().equals(column.getId()))
                    .count();
            if (otherActive < 1) {
                throw new IllegalArgumentException("Cannot delete the last active column on the board");
            }
        }

        long taskCount = taskRepository.countByWorkflowColumnId(column.getId());
        if (taskCount > 0) {
            ProjectWorkflowColumn fallback = resolveFallbackColumn(
                    projectId,
                    column,
                    fallbackColumnId,
                    activeColumns,
                    taskCount,
                    "deleting"
            );
            taskRepository.reassignColumnTasks(
                    column.getId(),
                    fallback,
                    fallback.getStatusCategory()
            );
        }

        columnRepository.delete(column);
        columnRepository.flush();
    }

    private void ensureDefaultColumnsInitialized(Project project, UUID creatorId) {
        UUID projectId = project.getId();
        if (columnRepository.existsByProjectId(projectId)) {
            return;
        }
        Object lock = initLocks.computeIfAbsent(projectId, k -> new Object());
        synchronized (lock) {
            if (columnRepository.existsByProjectId(projectId)) {
                return;
            }
            UUID effectiveCreator = creatorId != null
                    ? creatorId
                    : (project.getOwner() != null ? project.getOwner().getId() : null);

            List<ColumnSeed> defaults = buildTemplateSeeds(WorkflowTemplateType.STANDARD);
            List<ProjectWorkflowColumn> created = new ArrayList<>();
            int order = 0;
            for (ColumnSeed seed : defaults) {
                created.add(ProjectWorkflowColumn.builder()
                        .project(project)
                        .name(seed.name())
                        .description(seed.description())
                        .statusCategory(seed.statusCategory())
                        .color(seed.color())
                        .wipLimit(seed.wipLimit())
                        .enforceWipLimit(seed.enforceWipLimit())
                        .archived(false)
                        .systemDefault(seed.systemDefault())
                        .sortOrder(order++)
                        .createdById(effectiveCreator)
                        .build());
            }

            List<ProjectWorkflowColumn> saved = columnRepository.saveAllAndFlush(created);
            for (ProjectWorkflowColumn col : saved) {
                taskRepository.backfillTasksForStatus(projectId, col.getStatusCategory(), col);
            }
        }
    }

    private List<ColumnSeed> buildTemplateSeeds(WorkflowTemplateType template) {
        return switch (template) {
            case SOFTWARE_DEV -> List.of(
                    new ColumnSeed("Backlog", "Triaged engineering items awaiting sprint commitment", TaskStatus.TODO, "#64748b", null, false, true),
                    new ColumnSeed("Ready", "Scoped and ready to be pulled by developers", TaskStatus.TODO, "#0ea5e9", 8, false, false),
                    new ColumnSeed("In Progress", "Active implementation underway", TaskStatus.IN_PROGRESS, "#3b82f6", 5, false, true),
                    new ColumnSeed("Code Review", "Pull request open and awaiting peer review", TaskStatus.IN_PROGRESS, "#8b5cf6", 3, true, false),
                    new ColumnSeed("QA Verification", "Deployed to staging for quality validation", TaskStatus.IN_PROGRESS, "#f59e0b", 4, false, false),
                    new ColumnSeed("Completed", "Verified and released", TaskStatus.DONE, "#10b981", null, false, true),
                    new ColumnSeed("Cancelled", "Closed without implementation", TaskStatus.CANCELLED, "#ef4444", null, false, true)
            );
            case PRODUCT_DISCOVERY -> List.of(
                    new ColumnSeed("Opportunity Backlog", "Raw ideas and customer problems", TaskStatus.TODO, "#64748b", null, false, true),
                    new ColumnSeed("Discovery & Research", "User interviews and problem validation", TaskStatus.IN_PROGRESS, "#0ea5e9", 4, false, true),
                    new ColumnSeed("Prototyping", "Interactive design and feasibility spikes", TaskStatus.IN_PROGRESS, "#8b5cf6", 3, true, false),
                    new ColumnSeed("Validated & Ready", "Approved for delivery roadmap", TaskStatus.DONE, "#10b981", null, false, true),
                    new ColumnSeed("Parked / Dropped", "Deprioritized or invalidated hypotheses", TaskStatus.CANCELLED, "#ef4444", null, false, true)
            );
            case LEAN_KANBAN -> List.of(
                    new ColumnSeed("To Do", "Queued work items", TaskStatus.TODO, "#64748b", 10, false, true),
                    new ColumnSeed("Doing", "Strictly WIP-limited active focus", TaskStatus.IN_PROGRESS, "#3b82f6", 4, true, true),
                    new ColumnSeed("Blocked / Waiting", "Waiting on external dependency or unblock", TaskStatus.IN_PROGRESS, "#f59e0b", 2, false, false),
                    new ColumnSeed("Done", "Delivered value", TaskStatus.DONE, "#10b981", null, false, true),
                    new ColumnSeed("Cancelled", "Discarded items", TaskStatus.CANCELLED, "#ef4444", null, false, true)
            );
            case STANDARD -> List.of(
                    new ColumnSeed("To Do", "Tasks waiting to be started", TaskStatus.TODO, "#64748b", null, false, true),
                    new ColumnSeed("In Progress", "Tasks currently being worked on", TaskStatus.IN_PROGRESS, "#3b82f6", null, false, true),
                    new ColumnSeed("Completed", "Tasks successfully finished", TaskStatus.DONE, "#10b981", null, false, true),
                    new ColumnSeed("Cancelled", "Tasks cancelled or abandoned", TaskStatus.CANCELLED, "#ef4444", null, false, true)
            );
        };
    }

    private ProjectWorkflowColumn resolveFallbackColumn(
            UUID projectId,
            ProjectWorkflowColumn sourceColumn,
            UUID requestedFallbackId,
            List<ProjectWorkflowColumn> activeColumns,
            long taskCount,
            String operationVerb
    ) {
        if (requestedFallbackId != null) {
            if (requestedFallbackId.equals(sourceColumn.getId())) {
                throw new IllegalArgumentException("Fallback column must be different from the column being modified");
            }
            ProjectWorkflowColumn target = columnRepository.findByIdAndProjectId(requestedFallbackId, projectId)
                    .orElseThrow(() -> new IllegalArgumentException("Selected fallback column not found in project"));
            if (target.isArchived()) {
                throw new IllegalArgumentException("Fallback column cannot be archived");
            }
            return target;
        }

        // Auto-select another active column in the same status category if one exists
        for (ProjectWorkflowColumn candidate : activeColumns) {
            if (!candidate.getId().equals(sourceColumn.getId())
                    && candidate.getStatusCategory() == sourceColumn.getStatusCategory()) {
                return candidate;
            }
        }

        // Otherwise require explicit fallback selection when tasks are present, or pick first active column
        if (taskCount > 0) {
            for (ProjectWorkflowColumn candidate : activeColumns) {
                if (!candidate.getId().equals(sourceColumn.getId())) {
                    return candidate;
                }
            }
        }

        throw new IllegalArgumentException(
                "Column '" + sourceColumn.getName() + "' contains " + taskCount
                        + " task(s). Select a target column before " + operationVerb + "."
        );
    }

    private void validateUniqueActiveName(
            List<ProjectWorkflowColumn> activeColumns,
            String candidateName,
            UUID excludeColumnId
    ) {
        for (ProjectWorkflowColumn existing : activeColumns) {
            if (excludeColumnId != null && excludeColumnId.equals(existing.getId())) {
                continue;
            }
            if (existing.getName().equalsIgnoreCase(candidateName)) {
                throw new IllegalArgumentException(
                        "An active workflow column named '" + candidateName + "' already exists in this project"
                );
            }
        }
    }

    private UUID resolveCreatorId(Authentication authentication, Project project) {
        if (authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getName())) {
            return userRepository.findByEmail(authentication.getName())
                    .map(User::getId)
                    .orElse(project.getOwner() != null ? project.getOwner().getId() : null);
        }
        return project.getOwner() != null ? project.getOwner().getId() : null;
    }

    private String sanitizeColor(String color, String fallback) {
        if (color == null || color.isBlank()) {
            return fallback != null ? fallback : DEFAULT_COLOR;
        }
        return color.trim();
    }

    private String defaultColorForCategory(TaskStatus category) {
        if (category == null) {
            return DEFAULT_COLOR;
        }
        return switch (category) {
            case TODO -> "#64748b";
            case IN_PROGRESS -> "#3b82f6";
            case DONE -> "#10b981";
            case CANCELLED -> "#ef4444";
        };
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private List<WorkflowColumnResponse> toResponseList(UUID projectId, List<ProjectWorkflowColumn> columns) {
        if (columns.isEmpty()) {
            return List.of();
        }
        List<UUID> columnIds = columns.stream()
                .map(ProjectWorkflowColumn::getId)
                .filter(Objects::nonNull)
                .toList();

        Map<UUID, Long> countsByColumnId = new HashMap<>();
        if (!columnIds.isEmpty()) {
            List<Object[]> rows = taskRepository.countTasksByWorkflowColumnIds(columnIds);
            if (rows != null) {
                for (Object[] row : rows) {
                    if (row != null && row.length >= 2 && row[0] instanceof UUID cid) {
                        long cnt = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                        countsByColumnId.put(cid, cnt);
                    }
                }
            }
        }

        // Attribute any unmapped tasks in this project to the first active column of that statusCategory
        List<Object[]> unmappedRows = taskRepository.countUnmappedTasksByStatusForProject(projectId);
        if (unmappedRows != null && !unmappedRows.isEmpty()) {
            Map<TaskStatus, UUID> firstActiveColByStatus = new EnumMap<>(TaskStatus.class);
            for (ProjectWorkflowColumn col : columns) {
                if (!col.isArchived()) {
                    firstActiveColByStatus.putIfAbsent(col.getStatusCategory(), col.getId());
                }
            }
            for (Object[] row : unmappedRows) {
                if (row != null && row.length >= 2 && row[0] instanceof TaskStatus st) {
                    UUID targetColId = firstActiveColByStatus.get(st);
                    long extra = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                    if (targetColId != null && extra > 0) {
                        countsByColumnId.merge(targetColId, extra, Long::sum);
                    }
                }
            }
        }

        return columns.stream()
                .map(col -> toResponse(col, countsByColumnId.getOrDefault(col.getId(), 0L)))
                .toList();
    }

    private WorkflowColumnResponse toResponse(ProjectWorkflowColumn col, long taskCount) {
        Integer wip = col.getWipLimit();
        boolean atWip = wip != null && wip > 0 && taskCount >= wip;
        boolean exceeded = wip != null && wip > 0 && taskCount > wip;

        return new WorkflowColumnResponse(
                col.getId(),
                col.getProject() != null ? col.getProject().getId() : null,
                col.getName(),
                col.getDescription(),
                col.getStatusCategory(),
                col.getColor(),
                wip,
                col.isEnforceWipLimit(),
                col.isArchived(),
                col.isSystemDefault(),
                col.getSortOrder(),
                taskCount,
                atWip,
                exceeded,
                col.getCreatedById(),
                col.getCreatedAt(),
                col.getUpdatedAt()
        );
    }
}
