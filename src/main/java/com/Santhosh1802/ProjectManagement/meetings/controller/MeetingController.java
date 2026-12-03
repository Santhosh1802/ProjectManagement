package com.Santhosh1802.ProjectManagement.meetings.controller;

import com.Santhosh1802.ProjectManagement.meetings.dto.*;
import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingStatus;
import com.Santhosh1802.ProjectManagement.meetings.service.MeetingService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/meetings")
public class MeetingController {

    private final MeetingService meetingService;

    public MeetingController(MeetingService meetingService) {
        this.meetingService = meetingService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<MeetingResponse>>> listMeetings(
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            @RequestParam(required = false) MeetingStatus status,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) UUID chatChannelId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Meetings retrieved successfully",
                meetingService.listMeetings(workspaceId, status, projectId, chatChannelId, authentication)
        ));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MeetingResponse>> createMeeting(
            @Valid @RequestBody CreateMeetingRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        MeetingResponse created = meetingService.createMeeting(request, workspaceId, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Meeting created successfully",
                created
        ));
    }

    @GetMapping("/rtc-config")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<IceServerConfigResponse>> getRtcConfig(
            @RequestParam(required = false) UUID meetingId
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "RTC configuration retrieved successfully",
                meetingService.getRtcConfig(meetingId)
        ));
    }

    @GetMapping("/code/{joinCode}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<MeetingResponse>> getByJoinCode(
            @PathVariable String joinCode,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Meeting found",
                meetingService.getMeetingByJoinCode(joinCode, workspaceId, authentication)
        ));
    }

    @GetMapping("/{meetingId}")
    @PreAuthorize("@meetingAuthorization.canAccessMeeting(#meetingId, authentication)")
    public ResponseEntity<ApiResponse<MeetingResponse>> getMeeting(
            @PathVariable UUID meetingId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Meeting retrieved successfully",
                meetingService.getMeeting(meetingId, workspaceId, authentication)
        ));
    }

    @PostMapping("/{meetingId}/join")
    @PreAuthorize("@meetingAuthorization.canAccessMeeting(#meetingId, authentication)")
    public ResponseEntity<ApiResponse<MeetingResponse>> joinMeeting(
            @PathVariable UUID meetingId,
            @RequestBody(required = false) JoinMeetingRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Joined meeting successfully",
                meetingService.joinMeeting(meetingId, request, workspaceId, authentication)
        ));
    }

    @PostMapping("/{meetingId}/leave")
    @PreAuthorize("@meetingAuthorization.canAccessMeeting(#meetingId, authentication)")
    public ResponseEntity<ApiResponse<Void>> leaveMeeting(
            @PathVariable UUID meetingId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        meetingService.leaveMeeting(meetingId, workspaceId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Left meeting successfully",
                null
        ));
    }

    @PostMapping("/{meetingId}/end")
    @PreAuthorize("@meetingAuthorization.canModerateMeeting(#meetingId, authentication)")
    public ResponseEntity<ApiResponse<MeetingResponse>> endMeeting(
            @PathVariable UUID meetingId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Meeting ended successfully",
                meetingService.endMeeting(meetingId, workspaceId, authentication)
        ));
    }

    @PatchMapping("/{meetingId}/state")
    @PreAuthorize("@meetingAuthorization.canAccessMeeting(#meetingId, authentication)")
    public ResponseEntity<ApiResponse<MeetingParticipantResponse>> updateParticipantState(
            @PathVariable UUID meetingId,
            @RequestBody UpdateParticipantStateRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Participant state updated",
                meetingService.updateParticipantState(meetingId, request, workspaceId, authentication)
        ));
    }

    @PostMapping("/{meetingId}/participants/{targetUserId}/mute")
    @PreAuthorize("@meetingAuthorization.canModerateMeeting(#meetingId, authentication)")
    public ResponseEntity<ApiResponse<MeetingParticipantResponse>> hostMuteParticipant(
            @PathVariable UUID meetingId,
            @PathVariable UUID targetUserId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Participant muted",
                meetingService.hostMuteParticipant(meetingId, targetUserId, workspaceId, authentication)
        ));
    }

    @PatchMapping("/{meetingId}/notes")
    @PreAuthorize("@meetingAuthorization.canAccessMeeting(#meetingId, authentication)")
    public ResponseEntity<ApiResponse<MeetingResponse>> updateMeetingNotes(
            @PathVariable UUID meetingId,
            @Valid @RequestBody UpdateMeetingNotesRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Meeting notes updated",
                meetingService.updateMeetingNotes(meetingId, request, workspaceId, authentication)
        ));
    }
}
