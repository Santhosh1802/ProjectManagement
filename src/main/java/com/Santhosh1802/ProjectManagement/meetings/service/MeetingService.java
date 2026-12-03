package com.Santhosh1802.ProjectManagement.meetings.service;

import com.Santhosh1802.ProjectManagement.chat.entity.ChatChannel;
import com.Santhosh1802.ProjectManagement.chat.repository.ChatChannelRepository;
import com.Santhosh1802.ProjectManagement.meetings.authorization.MeetingAuthorization;
import com.Santhosh1802.ProjectManagement.meetings.dto.*;
import com.Santhosh1802.ProjectManagement.meetings.entity.*;
import com.Santhosh1802.ProjectManagement.meetings.media.RtcMediaProvider;
import com.Santhosh1802.ProjectManagement.meetings.repository.MeetingParticipantRepository;
import com.Santhosh1802.ProjectManagement.meetings.repository.MeetingRepository;
import com.Santhosh1802.ProjectManagement.platform.realtime.service.RealtimePushService;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.whiteboard.entity.Whiteboard;
import com.Santhosh1802.ProjectManagement.whiteboard.repository.WhiteboardRepository;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.service.WorkspaceService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MeetingService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final MeetingRepository meetingRepository;
    private final MeetingParticipantRepository participantRepository;
    private final WorkspaceService workspaceService;
    private final ProjectRepository projectRepository;
    private final ChatChannelRepository chatChannelRepository;
    private final WhiteboardRepository whiteboardRepository;
    private final UserRepository userRepository;
    private final MeetingAuthorization meetingAuthorization;
    private final RealtimePushService realtimePushService;
    private final RtcMediaProvider rtcMediaProvider;

    public MeetingService(
            MeetingRepository meetingRepository,
            MeetingParticipantRepository participantRepository,
            WorkspaceService workspaceService,
            ProjectRepository projectRepository,
            ChatChannelRepository chatChannelRepository,
            WhiteboardRepository whiteboardRepository,
            UserRepository userRepository,
            MeetingAuthorization meetingAuthorization,
            RealtimePushService realtimePushService,
            RtcMediaProvider rtcMediaProvider
    ) {
        this.meetingRepository = meetingRepository;
        this.participantRepository = participantRepository;
        this.workspaceService = workspaceService;
        this.projectRepository = projectRepository;
        this.chatChannelRepository = chatChannelRepository;
        this.whiteboardRepository = whiteboardRepository;
        this.userRepository = userRepository;
        this.meetingAuthorization = meetingAuthorization;
        this.realtimePushService = realtimePushService;
        this.rtcMediaProvider = rtcMediaProvider;
    }

    @Transactional(readOnly = true)
    public List<MeetingResponse> listMeetings(
            UUID workspaceId,
            MeetingStatus status,
            UUID projectId,
            UUID chatChannelId,
            Authentication authentication
    ) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);

        List<Meeting> meetings;
        if (projectId != null) {
            meetings = meetingRepository.findByWorkspaceIdAndProjectIdOrderByCreatedAtDesc(workspace.getId(), projectId);
        } else if (chatChannelId != null) {
            meetings = meetingRepository.findByWorkspaceIdAndChatChannelIdOrderByCreatedAtDesc(workspace.getId(), chatChannelId);
        } else if (status != null) {
            meetings = meetingRepository.findByWorkspaceIdAndStatusOrderByCreatedAtDesc(workspace.getId(), status);
        } else {
            meetings = meetingRepository.findByWorkspaceIdOrderByCreatedAtDesc(workspace.getId());
        }

        List<Meeting> accessible = meetings.stream()
                .filter(m -> status == null || m.getStatus() == status)
                .filter(m -> meetingAuthorization.canAccessMeetingEntity(m, authentication))
                .toList();

        if (accessible.isEmpty()) {
            return List.of();
        }

        List<UUID> meetingIds = accessible.stream().map(Meeting::getId).toList();
        Map<UUID, Long> activeCounts = participantRepository
                .countByMeetingIdsAndStatus(meetingIds, MeetingParticipantStatus.JOINED)
                .stream()
                .collect(Collectors.toMap(
                        row -> (UUID) row[0],
                        row -> ((Number) row[1]).longValue()
                ));

        return accessible.stream()
                .map(m -> toMeetingResponse(m, activeCounts.getOrDefault(m.getId(), 0L), List.of(), null))
                .toList();
    }

    @Transactional
    public MeetingResponse createMeeting(
            CreateMeetingRequest request,
            UUID workspaceId,
            Authentication authentication
    ) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);
        User host = resolveCurrentUser(authentication);

        Project project = null;
        if (request.projectId() != null) {
            project = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
            if (project.getWorkspace() == null || !project.getWorkspace().getId().equals(workspace.getId())) {
                throw new AccessDeniedException("Project does not belong to the active workspace");
            }
        }

        ChatChannel chatChannel = null;
        if (request.chatChannelId() != null) {
            chatChannel = chatChannelRepository.findById(request.chatChannelId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chat channel not found"));
            if (chatChannel.getWorkspace() == null || !chatChannel.getWorkspace().getId().equals(workspace.getId())) {
                throw new AccessDeniedException("Chat channel does not belong to the active workspace");
            }
        }

        Whiteboard whiteboard = null;
        if (request.whiteboardId() != null) {
            whiteboard = whiteboardRepository.findById(request.whiteboardId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Whiteboard not found"));
            if (whiteboard.getWorkspace() == null || !whiteboard.getWorkspace().getId().equals(workspace.getId())) {
                throw new AccessDeniedException("Whiteboard does not belong to the active workspace");
            }
        }

        MeetingMode mode = request.mode() != null ? request.mode() : MeetingMode.VIDEO;
        boolean isInstant = request.instant() == null
                ? request.scheduledStartAt() == null
                : request.instant();

        Instant now = Instant.now();
        MeetingStatus initialStatus = isInstant ? MeetingStatus.LIVE : MeetingStatus.SCHEDULED;

        Meeting meeting = Meeting.builder()
                .workspace(workspace)
                .project(project)
                .chatChannel(chatChannel)
                .whiteboard(whiteboard)
                .host(host)
                .title(request.title().trim())
                .description(request.description() != null ? request.description().trim() : null)
                .mode(mode)
                .status(initialStatus)
                .joinCode(generateUniqueJoinCode())
                .scheduledStartAt(request.scheduledStartAt())
                .scheduledEndAt(request.scheduledEndAt())
                .startedAt(isInstant ? now : null)
                .meetingNotes("")
                .build();

        Meeting saved = meetingRepository.save(meeting);

        List<MeetingParticipant> participants = new ArrayList<>();
        if (isInstant) {
            MeetingParticipant hostParticipant = MeetingParticipant.builder()
                    .meeting(saved)
                    .user(host)
                    .role(MeetingParticipantRole.HOST)
                    .status(MeetingParticipantStatus.JOINED)
                    .audioMuted(false)
                    .videoEnabled(mode == MeetingMode.VIDEO)
                    .screenSharing(false)
                    .handRaised(false)
                    .joinedAt(now)
                    .build();
            participants.add(participantRepository.save(hostParticipant));
        }

        return toMeetingResponse(
                saved,
                participants.size(),
                participants.stream().map(this::toParticipantResponse).toList(),
                rtcMediaProvider.resolveConfig(saved.getId())
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponse getMeeting(UUID meetingId, UUID workspaceId, Authentication authentication) {
        Meeting meeting = findAuthorizedMeeting(meetingId, workspaceId, authentication);
        return buildDetailedResponse(meeting);
    }

    @Transactional(readOnly = true)
    public MeetingResponse getMeetingByJoinCode(String joinCode, UUID workspaceId, Authentication authentication) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);
        Meeting meeting = meetingRepository.findByJoinCodeIgnoreCase(joinCode.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Meeting not found for join code"));
        if (!meeting.getWorkspace().getId().equals(workspace.getId())
                || !meetingAuthorization.canAccessMeetingEntity(meeting, authentication)) {
            throw new AccessDeniedException("You do not have access to this meeting");
        }
        return buildDetailedResponse(meeting);
    }

    @Transactional
    public MeetingResponse joinMeeting(
            UUID meetingId,
            JoinMeetingRequest request,
            UUID workspaceId,
            Authentication authentication
    ) {
        Meeting meeting = findAuthorizedMeeting(meetingId, workspaceId, authentication);
        if (meeting.getStatus() == MeetingStatus.ENDED) {
            throw new IllegalStateException("This meeting has already ended");
        }

        User actor = resolveCurrentUser(authentication);
        Instant now = Instant.now();

        if (meeting.getStatus() == MeetingStatus.SCHEDULED) {
            meeting.setStatus(MeetingStatus.LIVE);
            if (meeting.getStartedAt() == null) {
                meeting.setStartedAt(now);
            }
            meetingRepository.save(meeting);
        }

        boolean audioMuted = request != null && Boolean.TRUE.equals(request.audioMuted());
        boolean defaultVideo = meeting.getMode() == MeetingMode.VIDEO;
        boolean videoEnabled = request != null && request.videoEnabled() != null
                ? request.videoEnabled()
                : defaultVideo;

        MeetingParticipant participant = participantRepository
                .findByMeetingIdAndUserId(meeting.getId(), actor.getId())
                .orElseGet(() -> MeetingParticipant.builder()
                        .meeting(meeting)
                        .user(actor)
                        .role(meeting.getHost().getId().equals(actor.getId())
                                ? MeetingParticipantRole.HOST
                                : MeetingParticipantRole.PARTICIPANT)
                        .build());

        participant.setStatus(MeetingParticipantStatus.JOINED);
        participant.setAudioMuted(audioMuted);
        participant.setVideoEnabled(videoEnabled);
        participant.setScreenSharing(false);
        participant.setHandRaised(false);
        participant.setJoinedAt(now);
        participant.setLeftAt(null);

        MeetingParticipant savedParticipant = participantRepository.save(participant);

        broadcastSignal(
                meeting.getId(),
                "PARTICIPANT_JOINED",
                actor,
                null,
                Map.of("participant", toParticipantResponse(savedParticipant))
        );

        return buildDetailedResponse(meeting);
    }

    @Transactional
    public void leaveMeeting(UUID meetingId, UUID workspaceId, Authentication authentication) {
        Meeting meeting = findAuthorizedMeeting(meetingId, workspaceId, authentication);
        User actor = resolveCurrentUser(authentication);

        participantRepository.findByMeetingIdAndUserId(meeting.getId(), actor.getId())
                .ifPresent(p -> {
                    p.setStatus(MeetingParticipantStatus.LEFT);
                    p.setScreenSharing(false);
                    p.setHandRaised(false);
                    p.setLeftAt(Instant.now());
                    participantRepository.save(p);
                });

        broadcastSignal(
                meeting.getId(),
                "PARTICIPANT_LEFT",
                actor,
                null,
                Map.of("userId", actor.getId().toString())
        );
    }

    @Transactional
    public MeetingResponse endMeeting(UUID meetingId, UUID workspaceId, Authentication authentication) {
        Meeting meeting = findAuthorizedMeeting(meetingId, workspaceId, authentication);
        if (!meetingAuthorization.canModerateMeeting(meetingId, authentication)) {
            throw new AccessDeniedException("Only the meeting host or workspace admin can end the meeting");
        }
        User actor = resolveCurrentUser(authentication);
        Instant now = Instant.now();

        meeting.setStatus(MeetingStatus.ENDED);
        meeting.setEndedAt(now);
        meetingRepository.save(meeting);

        List<MeetingParticipant> active = participantRepository
                .findByMeetingIdAndStatusOrderByJoinedAtAsc(meeting.getId(), MeetingParticipantStatus.JOINED);
        for (MeetingParticipant p : active) {
            p.setStatus(MeetingParticipantStatus.LEFT);
            p.setScreenSharing(false);
            p.setHandRaised(false);
            p.setLeftAt(now);
        }
        participantRepository.saveAll(active);

        broadcastSignal(
                meeting.getId(),
                "MEETING_ENDED",
                actor,
                null,
                Map.of("endedAt", now.toString())
        );

        return buildDetailedResponse(meeting);
    }

    @Transactional
    public MeetingParticipantResponse updateParticipantState(
            UUID meetingId,
            UpdateParticipantStateRequest request,
            UUID workspaceId,
            Authentication authentication
    ) {
        Meeting meeting = findAuthorizedMeeting(meetingId, workspaceId, authentication);
        User actor = resolveCurrentUser(authentication);

        MeetingParticipant participant = participantRepository
                .findByMeetingIdAndUserId(meeting.getId(), actor.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "You have not joined this meeting"));

        if (request.audioMuted() != null) {
            participant.setAudioMuted(request.audioMuted());
        }
        if (request.videoEnabled() != null) {
            participant.setVideoEnabled(request.videoEnabled());
        }
        if (request.screenSharing() != null) {
            participant.setScreenSharing(request.screenSharing());
        }
        if (request.handRaised() != null) {
            participant.setHandRaised(request.handRaised());
        }

        MeetingParticipant saved = participantRepository.save(participant);
        MeetingParticipantResponse dto = toParticipantResponse(saved);

        broadcastSignal(
                meeting.getId(),
                "STATE_UPDATE",
                actor,
                null,
                Map.of("participant", dto)
        );

        return dto;
    }

    @Transactional
    public MeetingParticipantResponse hostMuteParticipant(
            UUID meetingId,
            UUID targetUserId,
            UUID workspaceId,
            Authentication authentication
    ) {
        Meeting meeting = findAuthorizedMeeting(meetingId, workspaceId, authentication);
        if (!meetingAuthorization.canModerateMeeting(meetingId, authentication)) {
            throw new AccessDeniedException("Only the meeting host or workspace admin can mute participants");
        }
        User actor = resolveCurrentUser(authentication);

        MeetingParticipant participant = participantRepository
                .findByMeetingIdAndUserId(meeting.getId(), targetUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participant not found in meeting"));

        participant.setAudioMuted(true);
        MeetingParticipant saved = participantRepository.save(participant);
        MeetingParticipantResponse dto = toParticipantResponse(saved);

        broadcastSignal(
                meeting.getId(),
                "HOST_MUTE",
                actor,
                targetUserId,
                Map.of("participant", dto)
        );

        return dto;
    }

    @Transactional
    public MeetingResponse updateMeetingNotes(
            UUID meetingId,
            UpdateMeetingNotesRequest request,
            UUID workspaceId,
            Authentication authentication
    ) {
        Meeting meeting = findAuthorizedMeeting(meetingId, workspaceId, authentication);
        User actor = resolveCurrentUser(authentication);

        if (request.meetingNotes() != null) {
            meeting.setMeetingNotes(request.meetingNotes());
        }
        if (request.whiteboardId() != null) {
            Whiteboard wb = whiteboardRepository.findById(request.whiteboardId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Whiteboard not found"));
            if (!wb.getWorkspace().getId().equals(meeting.getWorkspace().getId())) {
                throw new AccessDeniedException("Whiteboard does not belong to this workspace");
            }
            meeting.setWhiteboard(wb);
        }

        Meeting saved = meetingRepository.save(meeting);

        Map<String, Object> payload = new HashMap<>();
        payload.put("meetingNotes", saved.getMeetingNotes());
        payload.put("whiteboardId", saved.getWhiteboard() != null ? saved.getWhiteboard().getId().toString() : null);
        payload.put("whiteboardTitle", saved.getWhiteboard() != null ? saved.getWhiteboard().getTitle() : null);

        broadcastSignal(saved.getId(), "NOTES_UPDATED", actor, null, payload);

        return buildDetailedResponse(saved);
    }

    public IceServerConfigResponse getRtcConfig(UUID meetingId) {
        return rtcMediaProvider.resolveConfig(meetingId);
    }

    private Meeting findAuthorizedMeeting(UUID meetingId, UUID workspaceId, Authentication authentication) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);
        Meeting meeting = meetingRepository.findByIdAndWorkspaceId(meetingId, workspace.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Meeting not found"));
        if (!meetingAuthorization.canAccessMeetingEntity(meeting, authentication)) {
            throw new AccessDeniedException("You do not have access to this meeting");
        }
        return meeting;
    }

    private MeetingResponse buildDetailedResponse(Meeting meeting) {
        List<MeetingParticipant> allParticipants = participantRepository.findByMeetingIdOrderByJoinedAtAsc(meeting.getId());
        long activeCount = allParticipants.stream()
                .filter(p -> p.getStatus() == MeetingParticipantStatus.JOINED)
                .count();
        List<MeetingParticipantResponse> participantDtos = allParticipants.stream()
                .map(this::toParticipantResponse)
                .toList();
        return toMeetingResponse(
                meeting,
                activeCount,
                participantDtos,
                rtcMediaProvider.resolveConfig(meeting.getId())
        );
    }

    private void broadcastSignal(
            UUID meetingId,
            String type,
            User actor,
            UUID targetUserId,
            Map<String, Object> payload
    ) {
        MeetingSignalMessage signal = new MeetingSignalMessage(
                type,
                meetingId,
                actor.getId(),
                formatUserName(actor),
                targetUserId,
                null,
                null,
                payload,
                Instant.now()
        );
        realtimePushService.broadcastMeetingEvent(meetingId, signal);
    }

    private User resolveCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
    }

    private String generateUniqueJoinCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 9; i++) {
                if (i == 3 || i == 6) {
                    sb.append('-');
                }
                sb.append(CODE_ALPHABET.charAt(SECURE_RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (meetingRepository.findByJoinCodeIgnoreCase(candidate).isEmpty()) {
                return candidate;
            }
        }
        return UUID.randomUUID().toString().substring(0, 10).toUpperCase();
    }

    private String formatUserName(User user) {
        if (user == null) {
            return "Unknown";
        }
        String first = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String last = user.getLastName() != null ? user.getLastName().trim() : "";
        String full = (first + " " + last).trim();
        return full.isEmpty() ? user.getEmail() : full;
    }

    private MeetingParticipantResponse toParticipantResponse(MeetingParticipant p) {
        User user = p.getUser();
        return new MeetingParticipantResponse(
                p.getId(),
                user.getId(),
                formatUserName(user),
                user.getEmail(),
                user.getProfileImageUrl(),
                p.getRole(),
                p.getStatus(),
                p.isAudioMuted(),
                p.isVideoEnabled(),
                p.isScreenSharing(),
                p.isHandRaised(),
                p.getJoinedAt(),
                p.getLeftAt()
        );
    }

    private MeetingResponse toMeetingResponse(
            Meeting m,
            long activeParticipantCount,
            List<MeetingParticipantResponse> participants,
            IceServerConfigResponse rtcConfig
    ) {
        return new MeetingResponse(
                m.getId(),
                m.getWorkspace().getId(),
                m.getProject() != null ? m.getProject().getId() : null,
                m.getProject() != null ? m.getProject().getName() : null,
                m.getChatChannel() != null ? m.getChatChannel().getId() : null,
                m.getChatChannel() != null ? m.getChatChannel().getName() : null,
                m.getWhiteboard() != null ? m.getWhiteboard().getId() : null,
                m.getWhiteboard() != null ? m.getWhiteboard().getTitle() : null,
                m.getHost().getId(),
                formatUserName(m.getHost()),
                m.getHost().getEmail(),
                m.getTitle(),
                m.getDescription(),
                m.getMode(),
                m.getStatus(),
                m.getJoinCode(),
                m.getScheduledStartAt(),
                m.getScheduledEndAt(),
                m.getStartedAt(),
                m.getEndedAt(),
                m.getMeetingNotes(),
                activeParticipantCount,
                participants,
                rtcConfig,
                m.getCreatedAt(),
                m.getUpdatedAt()
        );
    }
}
