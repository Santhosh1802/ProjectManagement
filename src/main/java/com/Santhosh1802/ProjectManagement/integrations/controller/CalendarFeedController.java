package com.Santhosh1802.ProjectManagement.integrations.controller;

import com.Santhosh1802.ProjectManagement.integrations.dto.CalendarFeedTokenResponse;
import com.Santhosh1802.ProjectManagement.integrations.service.CalendarFeedService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
public class CalendarFeedController {

    private final CalendarFeedService calendarFeedService;

    public CalendarFeedController(CalendarFeedService calendarFeedService) {
        this.calendarFeedService = calendarFeedService;
    }

    @GetMapping("/api/integrations/calendar-feed/token")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CalendarFeedTokenResponse>> getCalendarFeedToken(
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Calendar feed token retrieved successfully",
                calendarFeedService.getOrCreateToken(authentication)
        ));
    }

    @PostMapping("/api/integrations/calendar-feed/rotate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CalendarFeedTokenResponse>> rotateCalendarFeedToken(
            @RequestParam(required = false) Boolean includeCompleted,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Calendar feed token rotated successfully",
                calendarFeedService.rotateToken(includeCompleted, authentication)
        ));
    }

    @GetMapping(value = "/api/public/calendar/{feedToken}.ics", produces = "text/calendar; charset=utf-8")
    public ResponseEntity<String> getPublicIcsFeed(@PathVariable String feedToken) {
        String ics = calendarFeedService.renderIcsFeed(feedToken);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/calendar; charset=utf-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"devflow-tasks.ics\"")
                .body(ics);
    }
}
