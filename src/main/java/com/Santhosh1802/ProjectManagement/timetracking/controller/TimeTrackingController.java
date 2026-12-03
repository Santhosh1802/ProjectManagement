package com.Santhosh1802.ProjectManagement.timetracking.controller;

import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.CreateTimeEntryRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.StartTimerRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.StopTimerRequest;
import com.Santhosh1802.ProjectManagement.timetracking.dto.TaskTimeSummaryResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.TimeEntryResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.TimesheetResponse;
import com.Santhosh1802.ProjectManagement.timetracking.dto.UpdateTimeEntryRequest;
import com.Santhosh1802.ProjectManagement.timetracking.service.TimeTrackingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/time-tracking")
@Validated
public class TimeTrackingController {

    private final TimeTrackingService timeTrackingService;

    public TimeTrackingController(TimeTrackingService timeTrackingService) {
        this.timeTrackingService = timeTrackingService;
    }

    @GetMapping("/timer/active")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TimeEntryResponse>> getActiveTimer(Authentication authentication) {
        TimeEntryResponse active = timeTrackingService.getActiveTimer(authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                active != null ? "Active timer retrieved successfully" : "No active timer running",
                active
        ));
    }

    @PostMapping("/timer/start")
    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canLogTimeOnTask(#request.taskId, authentication)")
    public ResponseEntity<ApiResponse<TimeEntryResponse>> startTimer(
            @Valid @RequestBody StartTimerRequest request,
            Authentication authentication
    ) {
        TimeEntryResponse started = timeTrackingService.startTimer(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Timer started successfully",
                started
        ));
    }

    @PostMapping("/timer/stop")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TimeEntryResponse>> stopTimer(
            @Valid @RequestBody(required = false) StopTimerRequest request,
            Authentication authentication
    ) {
        TimeEntryResponse stopped = timeTrackingService.stopTimer(request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Timer stopped and time logged successfully",
                stopped
        ));
    }

    @DeleteMapping("/timer/discard")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Boolean>> discardTimer(Authentication authentication) {
        boolean discarded = timeTrackingService.discardTimer(authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Active timer discarded",
                discarded
        ));
    }

    @PostMapping("/entries")
    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canLogTimeOnTask(#request.taskId, authentication)")
    public ResponseEntity<ApiResponse<TimeEntryResponse>> logManualTime(
            @Valid @RequestBody CreateTimeEntryRequest request,
            Authentication authentication
    ) {
        TimeEntryResponse created = timeTrackingService.logManualTime(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Time entry logged successfully",
                created
        ));
    }

    @PatchMapping("/entries/{entryId}")
    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canModifyTimeEntry(#entryId, authentication)")
    public ResponseEntity<ApiResponse<TimeEntryResponse>> updateTimeEntry(
            @PathVariable UUID entryId,
            @Valid @RequestBody UpdateTimeEntryRequest request
    ) {
        TimeEntryResponse updated = timeTrackingService.updateTimeEntry(entryId, request);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Time entry updated successfully",
                updated
        ));
    }

    @DeleteMapping("/entries/{entryId}")
    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canModifyTimeEntry(#entryId, authentication)")
    public ResponseEntity<ApiResponse<Boolean>> deleteTimeEntry(@PathVariable UUID entryId) {
        boolean deleted = timeTrackingService.deleteTimeEntry(entryId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Time entry deleted successfully",
                deleted
        ));
    }

    @GetMapping("/tasks/{taskId}/entries")
    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    public ResponseEntity<ApiResponse<TaskTimeSummaryResponse>> getTaskTimeSummary(@PathVariable UUID taskId) {
        TaskTimeSummaryResponse summary = timeTrackingService.getTaskTimeSummary(taskId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Task time summary retrieved successfully",
                summary
        ));
    }

    @GetMapping("/timesheet")
    @PreAuthorize("hasRole('ADMIN') or @timeTrackingAuthorization.canViewTimesheet(#userId, #projectId, authentication)")
    public ResponseEntity<ApiResponse<TimesheetResponse>> getTimesheet(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(defaultValue = "false") boolean billableOnly,
            Authentication authentication
    ) {
        TimesheetResponse timesheet = timeTrackingService.getTimesheet(
                weekStart,
                userId,
                projectId,
                billableOnly,
                authentication
        );
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Timesheet retrieved successfully",
                timesheet
        ));
    }
}
