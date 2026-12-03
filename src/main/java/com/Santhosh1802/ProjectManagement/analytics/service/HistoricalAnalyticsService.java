package com.Santhosh1802.ProjectManagement.analytics.service;

import com.Santhosh1802.ProjectManagement.analytics.dto.response.BottleneckItemDto;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.BurndownPointDto;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.CycleTimeSummaryDto;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.HistoricalAnalyticsResponse;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.TimeBudgetReportRowDto;
import com.Santhosh1802.ProjectManagement.analytics.dto.response.VelocityPointDto;
import com.Santhosh1802.ProjectManagement.analytics.entity.ProjectMetricSnapshot;
import com.Santhosh1802.ProjectManagement.analytics.repository.ProjectMetricSnapshotRepository;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.projects.authorization.ProjectAuthorization;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskPriority;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.timetracking.entity.BudgetHealthStatus;
import com.Santhosh1802.ProjectManagement.timetracking.repository.ProjectExpenseRepository;
import com.Santhosh1802.ProjectManagement.timetracking.repository.TimeEntryRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class HistoricalAnalyticsService {

    private static final DateTimeFormatter WEEK_LABEL_FMT = DateTimeFormatter.ofPattern("MMM dd");

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectMetricSnapshotRepository snapshotRepository;
    private final TimeEntryRepository timeEntryRepository;
    private final ProjectExpenseRepository projectExpenseRepository;
    private final ProjectAuthorization projectAuthorization;

    @Autowired
    public HistoricalAnalyticsService(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectMetricSnapshotRepository snapshotRepository,
            @Autowired(required = false) TimeEntryRepository timeEntryRepository,
            @Autowired(required = false) ProjectExpenseRepository projectExpenseRepository,
            @Autowired(required = false) ProjectAuthorization projectAuthorization
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.snapshotRepository = snapshotRepository;
        this.timeEntryRepository = timeEntryRepository;
        this.projectExpenseRepository = projectExpenseRepository;
        this.projectAuthorization = projectAuthorization;
    }

    @PreAuthorize("isAuthenticated()")
    public HistoricalAnalyticsResponse getHistoricalAnalytics(
            UUID projectId,
            int requestedDays,
            Authentication authentication,
            UUID workspaceId
    ) {
        int rangeDays = Math.max(7, Math.min(180, requestedDays));
        LocalDate rangeEnd = LocalDate.now(ZoneOffset.UTC);
        LocalDate rangeStart = rangeEnd.minusDays(rangeDays - 1L);

        List<Project> targetProjects;
        String projectName = "All Accessible Projects";

        if (projectId != null) {
            if (!SecurityUtil.isAdmin(authentication)
                    && projectAuthorization != null
                    && !projectAuthorization.canView(projectId, authentication)) {
                throw new AccessDeniedException("You do not have permission to view analytics for this project");
            }
            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new ProjectNotFoundException("Project id " + projectId + " not found"));
            targetProjects = List.of(project);
            projectName = project.getName();
        } else {
            targetProjects = resolveAccessibleProjects(authentication, workspaceId);
        }

        if (targetProjects.isEmpty()) {
            return HistoricalAnalyticsResponse.builder()
                    .projectId(projectId)
                    .projectName(projectName)
                    .rangeDays(rangeDays)
                    .rangeStart(rangeStart)
                    .rangeEnd(rangeEnd)
                    .burndown(Collections.emptyList())
                    .velocity(Collections.emptyList())
                    .cycleTime(CycleTimeSummaryDto.builder()
                            .avgCycleTimeHours(0)
                            .medianCycleTimeHours(0)
                            .avgLeadTimeHours(0)
                            .sampleSize(0)
                            .avgCycleTimeByPriority(initPriorityHoursMap())
                            .slowestTasks(Collections.emptyList())
                            .build())
                    .timeBudgetReport(Collections.emptyList())
                    .build();
        }

        List<UUID> projectIds = targetProjects.stream().map(Project::getId).toList();
        List<Task> tasks = taskRepository.findByProjectIdIn(projectIds);

        Map<LocalDate, ProjectMetricSnapshot> snapshotByDate = new HashMap<>();
        if (projectId != null && snapshotRepository != null) {
            for (ProjectMetricSnapshot snap : snapshotRepository
                    .findByProjectIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(projectId, rangeStart, rangeEnd)) {
                snapshotByDate.put(snap.getSnapshotDate(), snap);
            }
        }

        List<BurndownPointDto> burndown = buildBurndownSeries(tasks, snapshotByDate, rangeStart, rangeEnd, rangeDays);
        List<VelocityPointDto> velocity = buildVelocitySeries(tasks, projectIds, rangeStart, rangeEnd);
        CycleTimeSummaryDto cycleTime = buildCycleTimeSummary(tasks);
        List<TimeBudgetReportRowDto> timeBudgetReport = buildTimeBudgetReport(targetProjects, projectIds);

        return HistoricalAnalyticsResponse.builder()
                .projectId(projectId)
                .projectName(projectName)
                .rangeDays(rangeDays)
                .rangeStart(rangeStart)
                .rangeEnd(rangeEnd)
                .burndown(burndown)
                .velocity(velocity)
                .cycleTime(cycleTime)
                .timeBudgetReport(timeBudgetReport)
                .build();
    }

    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    @Transactional
    public BurndownPointDto captureDailySnapshot(@P("projectId") UUID projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project id " + projectId + " not found"));

        List<Task> tasks = taskRepository.findByProjectId(projectId);
        Instant now = Instant.now();
        int total = tasks.size();
        int todo = 0;
        int inProgress = 0;
        int done = 0;
        int cancelled = 0;
        int overdue = 0;

        for (Task t : tasks) {
            if (t.getTaskStatus() == TaskStatus.TODO) todo++;
            else if (t.getTaskStatus() == TaskStatus.IN_PROGRESS) inProgress++;
            else if (t.getTaskStatus() == TaskStatus.DONE) done++;
            else if (t.getTaskStatus() == TaskStatus.CANCELLED) cancelled++;

            if (t.getDueDate() != null
                    && t.getDueDate().isBefore(now)
                    && t.getTaskStatus() != TaskStatus.DONE
                    && t.getTaskStatus() != TaskStatus.CANCELLED) {
                overdue++;
            }
        }

        long loggedMinutes = 0L;
        BigDecimal laborCost = BigDecimal.ZERO;
        if (timeEntryRepository != null) {
            List<Object[]> rows = timeEntryRepository.summarizeProjectLaborBuckets(projectId);
            if (rows != null) {
                for (Object[] row : rows) {
                    boolean billable = Boolean.TRUE.equals(row[1]);
                    BigDecimal rate = row[2] != null ? toBigDecimal(row[2]) : project.getDefaultHourlyRate();
                    long mins = row[3] != null ? ((Number) row[3]).longValue() : 0L;
                    loggedMinutes += mins;
                    if (billable && rate != null && mins > 0) {
                        laborCost = laborCost.add(
                                BigDecimal.valueOf(mins)
                                        .multiply(rate)
                                        .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP)
                        );
                    }
                }
            }
        }

        BigDecimal expenses = projectExpenseRepository != null
                ? projectExpenseRepository.sumTotalAmountByProjectId(projectId)
                : BigDecimal.ZERO;
        if (expenses == null) {
            expenses = BigDecimal.ZERO;
        }
        BigDecimal totalBurn = laborCost.add(expenses).setScale(2, RoundingMode.HALF_UP);

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        ProjectMetricSnapshot snapshot = snapshotRepository
                .findByProjectIdAndSnapshotDate(projectId, today)
                .orElseGet(() -> ProjectMetricSnapshot.builder()
                        .project(project)
                        .snapshotDate(today)
                        .build());

        snapshot.setTotalTasks(total);
        snapshot.setTodoTasks(todo);
        snapshot.setInProgressTasks(inProgress);
        snapshot.setDoneTasks(done);
        snapshot.setCancelledTasks(cancelled);
        snapshot.setOverdueTasks(overdue);
        snapshot.setLoggedMinutes(loggedMinutes);
        snapshot.setTotalBurn(totalBurn);

        snapshotRepository.save(snapshot);

        long activeScope = Math.max(0L, (long) total - cancelled);
        long remaining = Math.max(0L, activeScope - done);

        return BurndownPointDto.builder()
                .date(today)
                .totalScope(activeScope)
                .remainingTasks(remaining)
                .completedTasks(done)
                .idealRemaining(0.0)
                .build();
    }

    private List<BurndownPointDto> buildBurndownSeries(
            List<Task> tasks,
            Map<LocalDate, ProjectMetricSnapshot> snapshotByDate,
            LocalDate rangeStart,
            LocalDate rangeEnd,
            int rangeDays
    ) {
        List<BurndownPointDto> points = new ArrayList<>(rangeDays);
        long initialRemaining = -1;

        for (int i = 0; i < rangeDays; i++) {
            LocalDate date = rangeStart.plusDays(i);
            long totalScope;
            long completedTasks;
            long remainingTasks;

            ProjectMetricSnapshot snap = snapshotByDate.get(date);
            if (snap != null) {
                totalScope = Math.max(0L, (long) snap.getTotalTasks() - snap.getCancelledTasks());
                completedTasks = snap.getDoneTasks();
                remainingTasks = Math.max(0L, totalScope - completedTasks);
            } else {
                Instant endOfDay = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
                long scope = 0;
                long done = 0;
                for (Task t : tasks) {
                    if (t.getTaskStatus() == TaskStatus.CANCELLED) {
                        continue;
                    }
                    Instant created = t.getCreatedAt();
                    if (created != null && !created.isBefore(endOfDay)) {
                        continue;
                    }
                    scope++;
                    if (t.getTaskStatus() == TaskStatus.DONE) {
                        Instant doneAt = t.getCompletedAt() != null ? t.getCompletedAt() : t.getUpdatedAt();
                        if (doneAt != null && doneAt.isBefore(endOfDay)) {
                            done++;
                        }
                    }
                }
                totalScope = scope;
                completedTasks = done;
                remainingTasks = Math.max(0L, scope - done);
            }

            if (initialRemaining < 0) {
                initialRemaining = Math.max(remainingTasks, totalScope);
            }
            double ideal = rangeDays > 1
                    ? round1(initialRemaining * (1.0 - ((double) i / (rangeDays - 1))))
                    : 0.0;

            points.add(BurndownPointDto.builder()
                    .date(date)
                    .totalScope(totalScope)
                    .remainingTasks(remainingTasks)
                    .completedTasks(completedTasks)
                    .idealRemaining(Math.max(0.0, ideal))
                    .build());
        }

        return points;
    }

    private List<VelocityPointDto> buildVelocitySeries(
            List<Task> tasks,
            List<UUID> projectIds,
            LocalDate rangeStart,
            LocalDate rangeEnd
    ) {
        LocalDate firstMonday = rangeStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate lastMonday = rangeEnd.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        Map<LocalDate, long[]> weekCounts = new LinkedHashMap<>();
        Map<LocalDate, Long> weekMinutes = new LinkedHashMap<>();

        for (LocalDate wk = firstMonday; !wk.isAfter(lastMonday); wk = wk.plusWeeks(1)) {
            weekCounts.put(wk, new long[]{0L, 0L});
            weekMinutes.put(wk, 0L);
        }

        for (Task t : tasks) {
            if (t.getCreatedAt() != null) {
                LocalDate createdWk = t.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate()
                        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                long[] counts = weekCounts.get(createdWk);
                if (counts != null) {
                    counts[0]++;
                }
            }
            if (t.getTaskStatus() == TaskStatus.DONE) {
                Instant doneAt = t.getCompletedAt() != null ? t.getCompletedAt() : t.getUpdatedAt();
                if (doneAt != null) {
                    LocalDate doneWk = doneAt.atZone(ZoneOffset.UTC).toLocalDate()
                            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                    long[] counts = weekCounts.get(doneWk);
                    if (counts != null) {
                        counts[1]++;
                    }
                }
            }
        }

        if (timeEntryRepository != null && !projectIds.isEmpty()) {
            Instant startInst = firstMonday.atStartOfDay(ZoneOffset.UTC).toInstant();
            Instant endInst = lastMonday.plusWeeks(1).atStartOfDay(ZoneOffset.UTC).toInstant();
            List<Object[]> timeRows = timeEntryRepository
                    .findCompletedStartAndMinutesByProjectIdsInRange(projectIds, startInst, endInst);
            if (timeRows != null) {
                for (Object[] row : timeRows) {
                    Instant startedAt = (Instant) row[0];
                    long mins = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                    if (startedAt != null) {
                        LocalDate wk = startedAt.atZone(ZoneOffset.UTC).toLocalDate()
                                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                        if (weekMinutes.containsKey(wk)) {
                            weekMinutes.put(wk, weekMinutes.get(wk) + mins);
                        }
                    }
                }
            }
        }

        List<VelocityPointDto> result = new ArrayList<>(weekCounts.size());
        for (Map.Entry<LocalDate, long[]> entry : weekCounts.entrySet()) {
            LocalDate wkStart = entry.getKey();
            long[] counts = entry.getValue();
            double hours = round1(weekMinutes.getOrDefault(wkStart, 0L) / 60.0);
            result.add(VelocityPointDto.builder()
                    .periodLabel(wkStart.format(WEEK_LABEL_FMT))
                    .periodStart(wkStart)
                    .periodEnd(wkStart.plusDays(6))
                    .createdCount(counts[0])
                    .completedCount(counts[1])
                    .loggedHours(hours)
                    .build());
        }
        return result;
    }

    private CycleTimeSummaryDto buildCycleTimeSummary(List<Task> tasks) {
        List<Double> cycleHoursList = new ArrayList<>();
        List<Double> leadHoursList = new ArrayList<>();
        Map<String, List<Double>> byPriority = new LinkedHashMap<>();
        for (TaskPriority p : TaskPriority.values()) {
            byPriority.put(p.name(), new ArrayList<>());
        }

        Instant now = Instant.now();
        List<BottleneckItemDto> openItems = new ArrayList<>();

        for (Task t : tasks) {
            if (t.getTaskStatus() == TaskStatus.DONE) {
                Instant completedAt = t.getCompletedAt() != null ? t.getCompletedAt() : t.getUpdatedAt();
                Instant startedAt = t.getStartedAt() != null ? t.getStartedAt() : t.getCreatedAt();
                if (completedAt != null && startedAt != null) {
                    double cycleHours = Math.max(0.1, Duration.between(startedAt, completedAt).toMinutes() / 60.0);
                    cycleHoursList.add(cycleHours);
                    if (t.getTaskPriority() != null) {
                        byPriority.computeIfAbsent(t.getTaskPriority().name(), k -> new ArrayList<>()).add(cycleHours);
                    }
                }
                if (completedAt != null && t.getCreatedAt() != null) {
                    double leadHours = Math.max(0.1, Duration.between(t.getCreatedAt(), completedAt).toMinutes() / 60.0);
                    leadHoursList.add(leadHours);
                }
            } else if (t.getTaskStatus() == TaskStatus.IN_PROGRESS || t.getTaskStatus() == TaskStatus.TODO) {
                Instant anchor = t.getStartedAt() != null ? t.getStartedAt() : t.getCreatedAt();
                double ageHours = anchor != null
                        ? Math.max(0.0, Duration.between(anchor, now).toMinutes() / 60.0)
                        : 0.0;
                boolean overdue = t.getDueDate() != null && t.getDueDate().isBefore(now);
                String assigneeName = t.getAssignedTo() != null
                        ? buildFullName(t.getAssignedTo())
                        : "Unassigned";

                openItems.add(BottleneckItemDto.builder()
                        .taskId(t.getId())
                        .title(t.getTitle())
                        .taskStatus(t.getTaskStatus().name())
                        .taskPriority(t.getTaskPriority() != null ? t.getTaskPriority().name() : "MEDIUM")
                        .assignedToName(assigneeName)
                        .ageHours(round1(ageHours))
                        .overdue(overdue)
                        .build());
            }
        }

        Collections.sort(cycleHoursList);
        double avgCycle = average(cycleHoursList);
        double medianCycle = median(cycleHoursList);
        double avgLead = average(leadHoursList);

        Map<String, Double> priorityAverages = new LinkedHashMap<>();
        for (Map.Entry<String, List<Double>> e : byPriority.entrySet()) {
            priorityAverages.put(e.getKey(), round1(average(e.getValue())));
        }

        List<BottleneckItemDto> slowest = openItems.stream()
                .sorted(Comparator.comparingDouble(BottleneckItemDto::getAgeHours).reversed())
                .limit(8)
                .toList();

        return CycleTimeSummaryDto.builder()
                .avgCycleTimeHours(round1(avgCycle))
                .medianCycleTimeHours(round1(medianCycle))
                .avgLeadTimeHours(round1(avgLead))
                .sampleSize(cycleHoursList.size())
                .avgCycleTimeByPriority(priorityAverages)
                .slowestTasks(slowest)
                .build();
    }

    private List<TimeBudgetReportRowDto> buildTimeBudgetReport(List<Project> projects, List<UUID> projectIds) {
        Map<UUID, Long> totalMinutesByProject = new HashMap<>();
        Map<UUID, Long> billableMinutesByProject = new HashMap<>();
        Map<UUID, BigDecimal> laborCostByProject = new HashMap<>();
        Map<UUID, Project> projectById = new HashMap<>();
        for (Project p : projects) {
            projectById.put(p.getId(), p);
        }

        if (timeEntryRepository != null && !projectIds.isEmpty()) {
            List<Object[]> rows = timeEntryRepository.summarizeByProjectIds(projectIds);
            if (rows != null) {
                for (Object[] row : rows) {
                    UUID pid = (UUID) row[0];
                    boolean billable = Boolean.TRUE.equals(row[1]);
                    Project proj = projectById.get(pid);
                    BigDecimal rate = row[2] != null
                            ? toBigDecimal(row[2])
                            : (proj != null ? proj.getDefaultHourlyRate() : null);
                    long mins = row[3] != null ? ((Number) row[3]).longValue() : 0L;

                    totalMinutesByProject.merge(pid, mins, Long::sum);
                    if (billable) {
                        billableMinutesByProject.merge(pid, mins, Long::sum);
                        if (rate != null && mins > 0) {
                            BigDecimal cost = BigDecimal.valueOf(mins)
                                    .multiply(rate)
                                    .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
                            laborCostByProject.merge(pid, cost, BigDecimal::add);
                        }
                    }
                }
            }
        }

        Map<UUID, BigDecimal> expensesByProject = new HashMap<>();
        if (projectExpenseRepository != null && !projectIds.isEmpty()) {
            List<Object[]> expRows = projectExpenseRepository.sumTotalAmountByProjectIds(projectIds);
            if (expRows != null) {
                for (Object[] row : expRows) {
                    UUID pid = (UUID) row[0];
                    BigDecimal amount = row[1] != null ? toBigDecimal(row[1]) : BigDecimal.ZERO;
                    expensesByProject.put(pid, amount);
                }
            }
        }

        List<TimeBudgetReportRowDto> report = new ArrayList<>(projects.size());
        for (Project p : projects) {
            long totalMins = totalMinutesByProject.getOrDefault(p.getId(), 0L);
            long billableMins = billableMinutesByProject.getOrDefault(p.getId(), 0L);
            BigDecimal labor = laborCostByProject.getOrDefault(p.getId(), BigDecimal.ZERO);
            BigDecimal exp = expensesByProject.getOrDefault(p.getId(), BigDecimal.ZERO);
            BigDecimal totalBurn = labor.add(exp).setScale(2, RoundingMode.HALF_UP);

            BigDecimal budget = p.getBudgetAmount();
            int threshold = p.getBudgetAlertThreshold() != null ? p.getBudgetAlertThreshold() : 80;
            Double burnPct = null;
            BudgetHealthStatus status = BudgetHealthStatus.UNCONFIGURED;

            if (budget != null && budget.compareTo(BigDecimal.ZERO) > 0) {
                burnPct = totalBurn.multiply(BigDecimal.valueOf(100))
                        .divide(budget, 1, RoundingMode.HALF_UP)
                        .doubleValue();
                if (totalBurn.compareTo(budget) > 0) {
                    status = BudgetHealthStatus.OVER_BUDGET;
                } else if (burnPct >= threshold) {
                    status = BudgetHealthStatus.WARNING;
                } else {
                    status = BudgetHealthStatus.HEALTHY;
                }
            }

            report.add(TimeBudgetReportRowDto.builder()
                    .projectId(p.getId())
                    .projectName(p.getName())
                    .projectStatus(p.getProjectStatus() != null ? p.getProjectStatus().name() : "ACTIVE")
                    .loggedHours(round1(totalMins / 60.0))
                    .billableHours(round1(billableMins / 60.0))
                    .budgetAmount(budget)
                    .budgetCurrency(p.getBudgetCurrency() != null ? p.getBudgetCurrency() : "USD")
                    .totalBurn(totalBurn)
                    .burnPercent(burnPct)
                    .healthStatus(status.name())
                    .build());
        }

        return report;
    }

    private List<Project> resolveAccessibleProjects(Authentication authentication, UUID workspaceId) {
        boolean isAdmin = SecurityUtil.isAdmin(authentication);
        List<Project> baseProjects;
        if (isAdmin) {
            baseProjects = workspaceId != null
                    ? projectRepository.findByWorkspaceId(workspaceId)
                    : projectRepository.findAll();
        } else {
            User user = userRepository.findByEmail(authentication.getName())
                    .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
            List<Project> owned = projectRepository.findProjectsByOwner(user);
            List<ProjectMember> memberships = projectMemberRepository
                    .findByUserId(user.getId(), Pageable.unpaged())
                    .getContent();
            Map<UUID, Project> projectMap = new LinkedHashMap<>();
            for (Project p : owned) {
                projectMap.put(p.getId(), p);
            }
            for (ProjectMember m : memberships) {
                if (m.getProject() != null) {
                    projectMap.putIfAbsent(m.getProject().getId(), m.getProject());
                }
            }
            baseProjects = new ArrayList<>(projectMap.values());
        }
        if (workspaceId == null) {
            return baseProjects;
        }
        return baseProjects.stream()
                .filter(p -> p.getWorkspace() != null && workspaceId.equals(p.getWorkspace().getId()))
                .toList();
    }

    private Map<String, Double> initPriorityHoursMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (TaskPriority p : TaskPriority.values()) {
            map.put(p.name(), 0.0);
        }
        return map;
    }

    private double average(List<Double> values) {
        if (values == null || values.isEmpty()) return 0.0;
        double sum = 0.0;
        for (double v : values) sum += v;
        return sum / values.size();
    }

    private double median(List<Double> sorted) {
        if (sorted == null || sorted.isEmpty()) return 0.0;
        int n = sorted.size();
        if (n % 2 == 1) return sorted.get(n / 2);
        return (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }

    private String buildFullName(User user) {
        String first = user.getFirstName() != null ? user.getFirstName() : "";
        String last = user.getLastName() != null ? user.getLastName() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? user.getEmail() : combined;
    }
}
