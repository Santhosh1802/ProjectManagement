package com.Santhosh1802.ProjectManagement.timetracking.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectRole;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.timetracking.dto.CreateProjectExpenseRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.MemberCapacityUtilizationDto;
import com.Santhosh1802.ProjectManagement.timetracking.dto.ProjectBudgetSummaryResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.ProjectExpenseResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.UpdateMemberCapacityRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.UpdateProjectBudgetRequest;
import com.Santhosh1802.ProjectManagement.timetracking.entity.BudgetHealthStatus;
import com.Santhosh1802.ProjectManagement.timetracking.entity.ProjectExpense;
import com.Santhosh1802.ProjectManagement.timetracking.event.ProjectBudgetUpdatedEvent;
import com.Santhosh1802.ProjectManagement.timetracking.event.ProjectExpenseLoggedEvent;
import com.Santhosh1802.ProjectManagement.timetracking.repository.ProjectExpenseRepository;
import com.Santhosh1802.ProjectManagement.timetracking.repository.TimeEntryRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ProjectBudgetService {

    private static final BigDecimal DEFAULT_WEEKLY_CAPACITY = new BigDecimal("40.00");

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TaskRepository taskRepository;
    private final TimeEntryRepository timeEntryRepository;
    private final ProjectExpenseRepository projectExpenseRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public ProjectBudgetService(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            TaskRepository taskRepository,
            TimeEntryRepository timeEntryRepository,
            ProjectExpenseRepository projectExpenseRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher
    ) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.taskRepository = taskRepository;
        this.timeEntryRepository = timeEntryRepository;
        this.projectExpenseRepository = projectExpenseRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    private static class MemberAccumulator {
        final UUID userId;
        final String fullName;
        final String email;
        final String projectRole;
        final BigDecimal weeklyCapacityHours;
        final BigDecimal effectiveHourlyRate;
        long openTaskCount = 0L;
        BigDecimal estimatedOpenHours = BigDecimal.ZERO;
        long loggedMinutesThisWeek = 0L;
        long totalLoggedMinutes = 0L;
        BigDecimal laborCost = BigDecimal.ZERO;

        MemberAccumulator(
                UUID userId,
                String fullName,
                String email,
                String projectRole,
                BigDecimal weeklyCapacityHours,
                BigDecimal effectiveHourlyRate
        ) {
            this.userId = userId;
            this.fullName = fullName;
            this.email = email;
            this.projectRole = projectRole;
            this.weeklyCapacityHours = weeklyCapacityHours;
            this.effectiveHourlyRate = effectiveHourlyRate;
        }
    }

    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.canView(#projectId, authentication)")
    public ProjectBudgetSummaryResponse getProjectBudgetSummary(@P("projectId") UUID projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project id " + projectId + " not found"));

        BigDecimal defaultRate = project.getDefaultHourlyRate();

        // 1. Seed member accumulators (project members + project owner fallback)
        Map<UUID, MemberAccumulator> memberMap = new LinkedHashMap<>();
        List<ProjectMember> members = projectMemberRepository.findByProjectId(projectId);
        for (ProjectMember pm : members) {
            User u = pm.getUser();
            if (u == null) continue;
            BigDecimal capacity = pm.getWeeklyCapacityHours() != null
                    ? pm.getWeeklyCapacityHours()
                    : DEFAULT_WEEKLY_CAPACITY;
            BigDecimal effectiveRate = pm.getHourlyRate() != null ? pm.getHourlyRate() : defaultRate;
            memberMap.put(u.getId(), new MemberAccumulator(
                    u.getId(),
                    buildFullName(u),
                    u.getEmail(),
                    pm.getProjectRole() != null ? pm.getProjectRole().name() : "MEMBER",
                    capacity,
                    effectiveRate
            ));
        }

        User owner = project.getOwner();
        if (owner != null && !memberMap.containsKey(owner.getId())) {
            memberMap.put(owner.getId(), new MemberAccumulator(
                    owner.getId(),
                    buildFullName(owner),
                    owner.getEmail(),
                    "OWNER",
                    DEFAULT_WEEKLY_CAPACITY,
                    defaultRate
            ));
        }

        // 2. Open task counts + estimated open hours per user (batch GROUP BY)
        List<Object[]> openWorkloadRows = taskRepository.summarizeOpenTaskWorkloadByProject(projectId);
        if (openWorkloadRows != null) {
            for (Object[] row : openWorkloadRows) {
                UUID uid = (UUID) row[0];
                long openCount = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                BigDecimal estHours = row[2] != null ? toBigDecimal(row[2]) : BigDecimal.ZERO;
                MemberAccumulator acc = memberMap.get(uid);
                if (acc != null) {
                    acc.openTaskCount = openCount;
                    acc.estimatedOpenHours = estHours;
                }
            }
        }

        // 3. Project labor buckets (batch GROUP BY userId, billable, rateSnapshot)
        long totalLoggedMinutes = 0L;
        long billableMinutes = 0L;
        BigDecimal totalLaborCost = BigDecimal.ZERO;

        List<Object[]> laborRows = timeEntryRepository.summarizeProjectLaborBuckets(projectId);
        if (laborRows != null) {
            for (Object[] row : laborRows) {
                UUID uid = (UUID) row[0];
                boolean isBillable = Boolean.TRUE.equals(row[1]);
                BigDecimal snapshotRate = row[2] != null ? toBigDecimal(row[2]) : null;
                long mins = row[3] != null ? ((Number) row[3]).longValue() : 0L;

                totalLoggedMinutes += mins;
                if (isBillable) {
                    billableMinutes += mins;
                }

                MemberAccumulator acc = memberMap.get(uid);
                BigDecimal appliedRate = snapshotRate != null
                        ? snapshotRate
                        : (acc != null ? acc.effectiveHourlyRate : defaultRate);

                BigDecimal bucketCost = BigDecimal.ZERO;
                if (isBillable && appliedRate != null && mins > 0) {
                    bucketCost = BigDecimal.valueOf(mins)
                            .multiply(appliedRate)
                            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
                    totalLaborCost = totalLaborCost.add(bucketCost);
                }

                if (acc != null) {
                    acc.totalLoggedMinutes += mins;
                    acc.laborCost = acc.laborCost.add(bucketCost);
                }
            }
        }

        // 4. Weekly logged minutes per user in current UTC week (Mon-Sun)
        LocalDate weekStart = LocalDate.now(ZoneOffset.UTC).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Instant rangeStart = weekStart.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant rangeEnd = weekStart.plusDays(7).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<Object[]> weeklyRows = timeEntryRepository.sumProjectMinutesByUserInRange(projectId, rangeStart, rangeEnd);
        if (weeklyRows != null) {
            for (Object[] row : weeklyRows) {
                UUID uid = (UUID) row[0];
                long mins = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                MemberAccumulator acc = memberMap.get(uid);
                if (acc != null) {
                    acc.loggedMinutesThisWeek = mins;
                }
            }
        }

        // 5. Project expenses
        List<ProjectExpense> expenseEntities = projectExpenseRepository.findAllByProjectIdOrderByDateDesc(projectId);
        BigDecimal expensesTotal = BigDecimal.ZERO;
        BigDecimal billableExpensesTotal = BigDecimal.ZERO;
        List<ProjectExpenseResponse> expenseResponses = new ArrayList<>(expenseEntities.size());
        for (ProjectExpense expense : expenseEntities) {
            expensesTotal = expensesTotal.add(expense.getAmount());
            if (expense.isBillable()) {
                billableExpensesTotal = billableExpensesTotal.add(expense.getAmount());
            }
            expenseResponses.add(toExpenseResponse(expense));
        }

        totalLaborCost = totalLaborCost.setScale(2, RoundingMode.HALF_UP);
        expensesTotal = expensesTotal.setScale(2, RoundingMode.HALF_UP);
        billableExpensesTotal = billableExpensesTotal.setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalBurn = totalLaborCost.add(expensesTotal).setScale(2, RoundingMode.HALF_UP);
        BigDecimal budgetAmount = project.getBudgetAmount();
        int alertThreshold = project.getBudgetAlertThreshold() != null ? project.getBudgetAlertThreshold() : 80;

        BigDecimal remainingBudget = null;
        Double burnPercent = null;
        BudgetHealthStatus healthStatus = BudgetHealthStatus.UNCONFIGURED;

        if (budgetAmount != null && budgetAmount.compareTo(BigDecimal.ZERO) > 0) {
            remainingBudget = budgetAmount.subtract(totalBurn).setScale(2, RoundingMode.HALF_UP);
            BigDecimal pct = totalBurn.multiply(BigDecimal.valueOf(100))
                    .divide(budgetAmount, 1, RoundingMode.HALF_UP);
            burnPercent = pct.doubleValue();

            if (totalBurn.compareTo(budgetAmount) > 0) {
                healthStatus = BudgetHealthStatus.OVER_BUDGET;
            } else if (burnPercent >= alertThreshold) {
                healthStatus = BudgetHealthStatus.WARNING;
            } else {
                healthStatus = BudgetHealthStatus.HEALTHY;
            }
        }

        List<MemberCapacityUtilizationDto> memberUtilizations = memberMap.values().stream()
                .map(acc -> {
                    BigDecimal weekHours = BigDecimal.valueOf(acc.loggedMinutesThisWeek)
                            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
                    BigDecimal totalHours = BigDecimal.valueOf(acc.totalLoggedMinutes)
                            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
                    double utilPct = acc.weeklyCapacityHours.compareTo(BigDecimal.ZERO) > 0
                            ? weekHours.multiply(BigDecimal.valueOf(100))
                                    .divide(acc.weeklyCapacityHours, 1, RoundingMode.HALF_UP)
                                    .doubleValue()
                            : 0.0;
                    boolean overallocated = acc.weeklyCapacityHours.compareTo(BigDecimal.ZERO) > 0
                            && (weekHours.compareTo(acc.weeklyCapacityHours) > 0
                            || acc.estimatedOpenHours.compareTo(acc.weeklyCapacityHours) > 0);

                    return MemberCapacityUtilizationDto.builder()
                            .userId(acc.userId)
                            .fullName(acc.fullName)
                            .email(acc.email)
                            .projectRole(acc.projectRole)
                            .weeklyCapacityHours(acc.weeklyCapacityHours)
                            .effectiveHourlyRate(acc.effectiveHourlyRate)
                            .openTaskCount(acc.openTaskCount)
                            .estimatedOpenHours(acc.estimatedOpenHours.setScale(2, RoundingMode.HALF_UP))
                            .loggedMinutesThisWeek(acc.loggedMinutesThisWeek)
                            .loggedHoursThisWeek(weekHours)
                            .totalLoggedMinutes(acc.totalLoggedMinutes)
                            .totalLoggedHours(totalHours)
                            .laborCost(acc.laborCost.setScale(2, RoundingMode.HALF_UP))
                            .weeklyUtilizationPercent(utilPct)
                            .overallocated(overallocated)
                            .build();
                })
                .toList();

        BigDecimal totalLoggedHours = BigDecimal.valueOf(totalLoggedMinutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);

        return ProjectBudgetSummaryResponse.builder()
                .projectId(project.getId())
                .budgetAmount(budgetAmount)
                .budgetCurrency(project.getBudgetCurrency() != null ? project.getBudgetCurrency() : "USD")
                .defaultHourlyRate(defaultRate)
                .budgetAlertThreshold(alertThreshold)
                .totalLoggedMinutes(totalLoggedMinutes)
                .billableMinutes(billableMinutes)
                .totalLoggedHours(totalLoggedHours)
                .laborCost(totalLaborCost)
                .expensesTotal(expensesTotal)
                .billableExpensesTotal(billableExpensesTotal)
                .totalBurn(totalBurn)
                .remainingBudget(remainingBudget)
                .burnPercent(burnPercent)
                .healthStatus(healthStatus)
                .memberUtilizations(memberUtilizations)
                .expenses(expenseResponses)
                .build();
    }

    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    @Transactional
    public ProjectBudgetSummaryResponse updateBudgetSettings(
            @P("projectId") UUID projectId,
            UpdateProjectBudgetRequest request,
            Authentication authentication
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project id " + projectId + " not found"));

        if (Boolean.TRUE.equals(request.getClearBudgetAmount())) {
            project.setBudgetAmount(null);
        } else if (request.getBudgetAmount() != null) {
            project.setBudgetAmount(request.getBudgetAmount());
        }

        if (request.getBudgetCurrency() != null && !request.getBudgetCurrency().isBlank()) {
            project.setBudgetCurrency(request.getBudgetCurrency().trim().toUpperCase());
        }

        if (Boolean.TRUE.equals(request.getClearDefaultHourlyRate())) {
            project.setDefaultHourlyRate(null);
        } else if (request.getDefaultHourlyRate() != null) {
            project.setDefaultHourlyRate(request.getDefaultHourlyRate());
        }

        if (request.getBudgetAlertThreshold() != null) {
            project.setBudgetAlertThreshold(request.getBudgetAlertThreshold());
        }

        projectRepository.save(project);

        if (eventPublisher != null) {
            UUID actorId = resolveOptionalActorId(authentication);
            eventPublisher.publishEvent(ProjectBudgetUpdatedEvent.of(
                    project.getId(),
                    actorId,
                    project.getBudgetAmount(),
                    project.getBudgetCurrency(),
                    project.getBudgetAlertThreshold() != null ? project.getBudgetAlertThreshold() : 80
            ));
        }

        return getProjectBudgetSummary(projectId);
    }

    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    @Transactional
    public ProjectBudgetSummaryResponse updateMemberCapacity(
            @P("projectId") UUID projectId,
            UUID userId,
            UpdateMemberCapacityRequest request
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project id " + projectId + " not found"));

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseGet(() -> {
                    if (project.getOwner() != null && project.getOwner().getId().equals(userId)) {
                        ProjectMember ownerMember = new ProjectMember();
                        ownerMember.setProject(project);
                        ownerMember.setUser(project.getOwner());
                        ownerMember.setProjectRole(ProjectRole.MANAGER);
                        ownerMember.setWeeklyCapacityHours(DEFAULT_WEEKLY_CAPACITY);
                        return ownerMember;
                    }
                    throw new IllegalArgumentException("User is not a member of this project");
                });

        member.setWeeklyCapacityHours(request.getWeeklyCapacityHours());
        if (Boolean.TRUE.equals(request.getClearHourlyRate())) {
            member.setHourlyRate(null);
        } else if (request.getHourlyRate() != null) {
            member.setHourlyRate(request.getHourlyRate());
        }

        projectMemberRepository.save(member);
        return getProjectBudgetSummary(projectId);
    }

    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    @Transactional
    public ProjectExpenseResponse createExpense(
            @P("projectId") UUID projectId,
            CreateProjectExpenseRequest request,
            Authentication authentication
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project id " + projectId + " not found"));

        User actor = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        ProjectExpense expense = ProjectExpense.builder()
                .project(project)
                .title(request.getTitle().trim())
                .category(request.getCategory())
                .amount(request.getAmount())
                .incurredDate(request.getIncurredDate() != null ? request.getIncurredDate() : LocalDate.now(ZoneOffset.UTC))
                .notes(normalizeNotes(request.getNotes()))
                .billable(request.getBillable() == null || request.getBillable())
                .createdBy(actor)
                .build();

        ProjectExpense saved = projectExpenseRepository.save(expense);

        if (eventPublisher != null) {
            eventPublisher.publishEvent(ProjectExpenseLoggedEvent.of(
                    saved.getId(),
                    project.getId(),
                    actor.getId(),
                    saved.getTitle(),
                    saved.getCategory(),
                    saved.getAmount(),
                    project.getBudgetCurrency() != null ? project.getBudgetCurrency() : "USD"
            ));
        }

        return toExpenseResponse(saved);
    }

    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.isOwner(#projectId, authentication)")
    @Transactional
    public boolean deleteExpense(
            @P("projectId") UUID projectId,
            UUID expenseId
    ) {
        ProjectExpense expense = projectExpenseRepository.findByIdAndProjectId(expenseId, projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project expense not found"));
        projectExpenseRepository.delete(expense);
        return true;
    }

    private ProjectExpenseResponse toExpenseResponse(ProjectExpense expense) {
        User creator = expense.getCreatedBy();
        return ProjectExpenseResponse.builder()
                .id(expense.getId())
                .projectId(expense.getProject().getId())
                .title(expense.getTitle())
                .category(expense.getCategory())
                .amount(expense.getAmount())
                .incurredDate(expense.getIncurredDate())
                .notes(expense.getNotes())
                .billable(expense.isBillable())
                .createdById(creator != null ? creator.getId() : null)
                .createdByName(creator != null ? buildFullName(creator) : "Unknown User")
                .createdAt(expense.getCreatedAt())
                .build();
    }

    private UUID resolveOptionalActorId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).map(User::getId).orElse(null);
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val instanceof BigDecimal bd) {
            return bd;
        }
        if (val instanceof Number num) {
            return BigDecimal.valueOf(num.doubleValue());
        }
        return BigDecimal.ZERO;
    }

    private String normalizeNotes(String notes) {
        if (notes == null) {
            return null;
        }
        String trimmed = notes.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String buildFullName(User user) {
        if (user == null) {
            return "Unknown User";
        }
        String first = user.getFirstName() != null ? user.getFirstName() : "";
        String last = user.getLastName() != null ? user.getLastName() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? user.getEmail() : combined;
    }
}
