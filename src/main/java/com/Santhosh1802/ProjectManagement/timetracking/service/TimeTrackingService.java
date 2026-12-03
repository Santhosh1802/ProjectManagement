package com.Santhosh1802.ProjectManagement.timetracking.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.timetracking.dto.CreateTimeEntryRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.StartTimerRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.StopTimerRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.TaskTimeSummaryResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.TimeEntryResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.TimesheetResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.UpdateTimeEntryRequest;
import com.Santhosh1802.ProjectManagement.timetracking.entity.TimeEntry;
import com.Santhosh1802.ProjectManagement.timetracking.event.TimeLoggedEvent;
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
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TimeTrackingService {

    private final TimeEntryRepository timeEntryRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Autowired
    public TimeTrackingService(
            TimeEntryRepository timeEntryRepository,
            TaskRepository taskRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher
    ) {
        this.timeEntryRepository = timeEntryRepository;
        this.taskRepository = taskRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    @PreAuthorize("isAuthenticated()")
    public TimeEntryResponse getActiveTimer(Authentication authentication) {
        User currentUser = resolveCurrentUser(authentication);
        return timeEntryRepository.findRunningByUserId(currentUser.getId())
                .map(this::toResponse)
                .orElse(null);
    }

    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canLogTimeOnTask(#request.taskId, authentication)")
    @Transactional
    public TimeEntryResponse startTimer(
            @P("request") StartTimerRequest request,
            Authentication authentication
    ) {
        User currentUser = resolveCurrentUser(authentication);
        Task task = taskRepository.findById(request.getTaskId())
                .orElseThrow(() -> new TaskNotFoundException("Task of id : " + request.getTaskId() + " not found"));

        Instant now = Instant.now();

        // Atomically finalize any existing active timer so the partial unique index stays satisfied
        Optional<TimeEntry> existingRunning = timeEntryRepository.findRunningByUserId(currentUser.getId());
        if (existingRunning.isPresent()) {
            TimeEntry prev = existingRunning.get();
            finalizeRunningEntry(prev, now, null, null);
            timeEntryRepository.saveAndFlush(prev);
        }

        Project project = task.getProject();
        BigDecimal rateSnapshot = resolveEffectiveHourlyRate(project, currentUser.getId());

        TimeEntry entry = TimeEntry.builder()
                .task(task)
                .project(project)
                .user(currentUser)
                .description(normalizeDescription(request.getDescription()))
                .startedAt(now)
                .billable(request.getBillable() == null || request.getBillable())
                .hourlyRateSnapshot(rateSnapshot)
                .running(true)
                .build();

        TimeEntry saved = timeEntryRepository.save(entry);
        return toResponse(saved);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public TimeEntryResponse stopTimer(StopTimerRequest request, Authentication authentication) {
        User currentUser = resolveCurrentUser(authentication);
        TimeEntry runningEntry = timeEntryRepository.findRunningByUserId(currentUser.getId())
                .orElseThrow(() -> new IllegalArgumentException("No active timer is currently running"));

        Instant now = Instant.now();
        String requestedDesc = request != null ? request.getDescription() : null;
        Boolean requestedBillable = request != null ? request.getBillable() : null;

        finalizeRunningEntry(runningEntry, now, requestedDesc, requestedBillable);
        TimeEntry saved = timeEntryRepository.save(runningEntry);
        return toResponse(saved);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public boolean discardTimer(Authentication authentication) {
        User currentUser = resolveCurrentUser(authentication);
        Optional<TimeEntry> runningEntry = timeEntryRepository.findRunningByUserId(currentUser.getId());
        runningEntry.ifPresent(timeEntryRepository::delete);
        return true;
    }

    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canLogTimeOnTask(#request.taskId, authentication)")
    @Transactional
    public TimeEntryResponse logManualTime(
            @P("request") CreateTimeEntryRequest request,
            Authentication authentication
    ) {
        User currentUser = resolveCurrentUser(authentication);
        Task task = taskRepository.findById(request.getTaskId())
                .orElseThrow(() -> new TaskNotFoundException("Task of id : " + request.getTaskId() + " not found"));

        int minutes = request.getDurationMinutes();
        Instant startedAt = request.getStartedAt() != null
                ? request.getStartedAt()
                : Instant.now().minus(Duration.ofMinutes(minutes));
        Instant endedAt = startedAt.plus(Duration.ofMinutes(minutes));

        Project project = task.getProject();
        BigDecimal rateSnapshot = resolveEffectiveHourlyRate(project, currentUser.getId());

        TimeEntry entry = TimeEntry.builder()
                .task(task)
                .project(project)
                .user(currentUser)
                .description(normalizeDescription(request.getDescription()))
                .startedAt(startedAt)
                .endedAt(endedAt)
                .durationMinutes(minutes)
                .billable(request.getBillable() == null || request.getBillable())
                .hourlyRateSnapshot(rateSnapshot)
                .running(false)
                .build();

        TimeEntry saved = timeEntryRepository.save(entry);
        publishTimeLoggedEvent(saved);
        return toResponse(saved);
    }

    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canModifyTimeEntry(#entryId, authentication)")
    @Transactional
    public TimeEntryResponse updateTimeEntry(
            @P("entryId") UUID entryId,
            UpdateTimeEntryRequest request
    ) {
        TimeEntry entry = timeEntryRepository.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Time entry not found"));

        if (request.getDescription() != null) {
            entry.setDescription(normalizeDescription(request.getDescription()));
        }
        if (request.getBillable() != null) {
            entry.setBillable(request.getBillable());
        }

        if (entry.isRunning()) {
            if (request.getDurationMinutes() != null) {
                throw new IllegalArgumentException("Stop the active timer before editing its duration");
            }
        } else {
            if (request.getStartedAt() != null) {
                entry.setStartedAt(request.getStartedAt());
            }
            if (request.getDurationMinutes() != null) {
                entry.setDurationMinutes(request.getDurationMinutes());
            }
            if (entry.getStartedAt() != null && entry.getDurationMinutes() != null) {
                entry.setEndedAt(entry.getStartedAt().plus(Duration.ofMinutes(entry.getDurationMinutes())));
            }
        }

        TimeEntry saved = timeEntryRepository.save(entry);
        return toResponse(saved);
    }

    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canModifyTimeEntry(#entryId, authentication)")
    @Transactional
    public boolean deleteTimeEntry(@P("entryId") UUID entryId) {
        TimeEntry entry = timeEntryRepository.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Time entry not found"));
        timeEntryRepository.delete(entry);
        return true;
    }

    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    public TaskTimeSummaryResponse getTaskTimeSummary(@P("taskId") UUID taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task of id : " + taskId + " not found"));

        List<TimeEntry> entries = timeEntryRepository.findAllByTaskIdWithDetails(taskId);
        long loggedMinutes = 0L;
        long billableMinutes = 0L;
        for (TimeEntry entry : entries) {
            if (!entry.isRunning() && entry.getDurationMinutes() != null) {
                int mins = entry.getDurationMinutes();
                loggedMinutes += mins;
                if (entry.isBillable()) {
                    billableMinutes += mins;
                }
            }
        }

        BigDecimal loggedHours = BigDecimal.valueOf(loggedMinutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);

        BigDecimal estimatedHours = task.getEstimatedHours();
        Double progressPercent = null;
        boolean overrun = false;
        if (estimatedHours != null && estimatedHours.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal pct = loggedHours.multiply(BigDecimal.valueOf(100))
                    .divide(estimatedHours, 1, RoundingMode.HALF_UP);
            progressPercent = pct.doubleValue();
            overrun = loggedHours.compareTo(estimatedHours) > 0;
        }

        return TaskTimeSummaryResponse.builder()
                .taskId(task.getId())
                .estimatedHours(estimatedHours)
                .loggedMinutes(loggedMinutes)
                .billableMinutes(billableMinutes)
                .loggedHours(loggedHours)
                .progressPercent(progressPercent)
                .overrun(overrun)
                .entries(entries.stream().map(this::toResponse).toList())
                .build();
    }

    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canViewTimesheet(#userId, #projectId, authentication)")
    public TimesheetResponse getTimesheet(
            LocalDate weekStart,
            @P("userId") UUID userId,
            @P("projectId") UUID projectId,
            boolean billableOnly,
            Authentication authentication
    ) {
        User currentUser = resolveCurrentUser(authentication);
        User targetUser = (userId == null || userId.equals(currentUser.getId()))
                ? currentUser
                : userRepository.findById(userId)
                        .orElseThrow(() -> new UserNotFoundException("User not found"));

        LocalDate resolvedWeekStart = (weekStart != null ? weekStart : LocalDate.now(ZoneOffset.UTC))
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate resolvedWeekEnd = resolvedWeekStart.plusDays(6);

        Instant rangeStart = resolvedWeekStart.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant rangeEnd = resolvedWeekEnd.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<TimeEntry> entries = projectId != null
                ? timeEntryRepository.findCompletedByUserAndProjectInRange(targetUser.getId(), projectId, rangeStart, rangeEnd)
                : timeEntryRepository.findCompletedByUserInRange(targetUser.getId(), rangeStart, rangeEnd);

        if (billableOnly) {
            entries = entries.stream().filter(TimeEntry::isBillable).toList();
        }

        Map<String, Long> dailyMinutes = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            dailyMinutes.put(resolvedWeekStart.plusDays(i).toString(), 0L);
        }

        long totalMinutes = 0L;
        long billableMinutes = 0L;
        BigDecimal totalBillableAmount = BigDecimal.ZERO;

        for (TimeEntry entry : entries) {
            int mins = entry.getDurationMinutes() != null ? entry.getDurationMinutes() : 0;
            totalMinutes += mins;

            String dayKey = entry.getStartedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
            if (dailyMinutes.containsKey(dayKey)) {
                dailyMinutes.put(dayKey, dailyMinutes.get(dayKey) + mins);
            }

            if (entry.isBillable()) {
                billableMinutes += mins;
                totalBillableAmount = totalBillableAmount.add(computeBillableAmount(entry));
            }
        }

        BigDecimal totalHours = BigDecimal.valueOf(totalMinutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);

        return TimesheetResponse.builder()
                .weekStart(resolvedWeekStart)
                .weekEnd(resolvedWeekEnd)
                .userId(targetUser.getId())
                .userFullName(buildFullName(targetUser))
                .totalMinutes(totalMinutes)
                .billableMinutes(billableMinutes)
                .totalHours(totalHours)
                .billableAmount(totalBillableAmount.setScale(2, RoundingMode.HALF_UP))
                .dailyMinutes(dailyMinutes)
                .entries(entries.stream().map(this::toResponse).toList())
                .build();
    }

    private void finalizeRunningEntry(
            TimeEntry entry,
            Instant stoppedAt,
            String overrideDescription,
            Boolean overrideBillable
    ) {
        long elapsedSeconds = Math.max(1L, Duration.between(entry.getStartedAt(), stoppedAt).getSeconds());
        int durationMinutes = (int) Math.max(1L, Math.min(1440L, Math.round(elapsedSeconds / 60.0)));

        entry.setEndedAt(stoppedAt);
        entry.setDurationMinutes(durationMinutes);
        entry.setRunning(false);
        if (overrideDescription != null) {
            entry.setDescription(normalizeDescription(overrideDescription));
        }
        if (overrideBillable != null) {
            entry.setBillable(overrideBillable);
        }
        publishTimeLoggedEvent(entry);
    }

    private void publishTimeLoggedEvent(TimeEntry entry) {
        if (eventPublisher == null || entry.getDurationMinutes() == null) {
            return;
        }
        eventPublisher.publishEvent(TimeLoggedEvent.of(
                entry.getId(),
                entry.getTask().getId(),
                entry.getProject().getId(),
                entry.getUser().getId(),
                entry.getTask().getTitle(),
                entry.getDurationMinutes(),
                entry.isBillable()
        ));
    }

    private BigDecimal resolveEffectiveHourlyRate(Project project, UUID userId) {
        if (project == null) {
            return null;
        }
        Optional<ProjectMember> memberOpt = projectMemberRepository.findByProjectIdAndUserId(project.getId(), userId);
        if (memberOpt.isPresent() && memberOpt.get().getHourlyRate() != null) {
            return memberOpt.get().getHourlyRate();
        }
        return project.getDefaultHourlyRate();
    }

    private User resolveCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UserNotFoundException("Authenticated user not found");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
    }

    private String normalizeDescription(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private BigDecimal computeBillableAmount(TimeEntry entry) {
        if (!entry.isBillable() || entry.getHourlyRateSnapshot() == null || entry.getDurationMinutes() == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(entry.getDurationMinutes())
                .multiply(entry.getHourlyRateSnapshot())
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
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

    private TimeEntryResponse toResponse(TimeEntry entry) {
        return TimeEntryResponse.builder()
                .id(entry.getId())
                .taskId(entry.getTask().getId())
                .taskTitle(entry.getTask().getTitle())
                .projectId(entry.getProject().getId())
                .projectName(entry.getProject().getName())
                .userId(entry.getUser().getId())
                .userFullName(buildFullName(entry.getUser()))
                .userEmail(entry.getUser().getEmail())
                .description(entry.getDescription())
                .startedAt(entry.getStartedAt())
                .endedAt(entry.getEndedAt())
                .durationMinutes(entry.getDurationMinutes())
                .billable(entry.isBillable())
                .hourlyRateSnapshot(entry.getHourlyRateSnapshot())
                .billableAmount(computeBillableAmount(entry))
                .running(entry.isRunning())
                .createdAt(entry.getCreatedAt())
                .updatedAt(entry.getUpdatedAt())
                .build();
    }
}
