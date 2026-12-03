package com.Santhosh1802.ProjectManagement.integrations.service;

import com.Santhosh1802.ProjectManagement.integrations.dto.CalendarFeedTokenResponse;
import com.Santhosh1802.ProjectManagement.integrations.entity.CalendarFeedToken;
import com.Santhosh1802.ProjectManagement.integrations.repository.CalendarFeedTokenRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CalendarFeedService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final DateTimeFormatter ICS_UTC_FMT = DateTimeFormatter
            .ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC);

    private final CalendarFeedTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    public CalendarFeedService(
            CalendarFeedTokenRepository tokenRepository,
            UserRepository userRepository,
            TaskRepository taskRepository
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public CalendarFeedTokenResponse getOrCreateToken(Authentication authentication) {
        User user = resolveUser(authentication);
        CalendarFeedToken token = tokenRepository.findByUserId(user.getId())
                .orElseGet(() -> tokenRepository.save(CalendarFeedToken.builder()
                        .user(user)
                        .feedToken(generateToken())
                        .includeCompleted(false)
                        .rotatedAt(Instant.now())
                        .build()));
        return toResponse(token);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public CalendarFeedTokenResponse rotateToken(Boolean includeCompleted, Authentication authentication) {
        User user = resolveUser(authentication);
        CalendarFeedToken token = tokenRepository.findByUserId(user.getId())
                .orElseGet(() -> CalendarFeedToken.builder().user(user).build());
        token.setFeedToken(generateToken());
        if (includeCompleted != null) {
            token.setIncludeCompleted(includeCompleted);
        }
        token.setRotatedAt(Instant.now());
        return toResponse(tokenRepository.save(token));
    }

    public String renderIcsFeed(String feedToken) {
        CalendarFeedToken token = tokenRepository.findByFeedToken(feedToken)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired calendar feed token"));

        User user = token.getUser();
        List<Task> assignedTasks = taskRepository.findByAnyAssignee(user, PageRequest.of(0, 250)).getContent();

        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\n");
        sb.append("VERSION:2.0\r\n");
        sb.append("PRODID:-//DevFlow//ProjectManagement Calendar//EN\r\n");
        sb.append("CALSCALE:GREGORIAN\r\n");
        sb.append("METHOD:PUBLISH\r\n");
        sb.append("X-WR-CALNAME:DevFlow Tasks\r\n");

        String dtStamp = ICS_UTC_FMT.format(Instant.now());
        for (Task t : assignedTasks) {
            if (t.getDueDate() == null) {
                continue;
            }
            if (!token.isIncludeCompleted()
                    && (t.getTaskStatus() == TaskStatus.DONE || t.getTaskStatus() == TaskStatus.CANCELLED)) {
                continue;
            }
            Instant start = t.getStartDate() != null && t.getStartDate().isBefore(t.getDueDate())
                    ? t.getStartDate()
                    : t.getDueDate().minusSeconds(3600);
            String projectName = t.getProject() != null ? t.getProject().getName() : "Project";

            sb.append("BEGIN:VEVENT\r\n");
            sb.append("UID:task-").append(t.getId()).append("@devflow.local\r\n");
            sb.append("DTSTAMP:").append(dtStamp).append("\r\n");
            sb.append("DTSTART:").append(ICS_UTC_FMT.format(start)).append("\r\n");
            sb.append("DTEND:").append(ICS_UTC_FMT.format(t.getDueDate())).append("\r\n");
            sb.append("SUMMARY:").append(escapeIcs("[" + projectName + "] " + t.getTitle())).append("\r\n");
            sb.append("DESCRIPTION:").append(escapeIcs(
                    "Status: " + t.getTaskStatus() + " | Priority: " + t.getTaskPriority()
                            + (t.getDescription() != null ? "\\n" + t.getDescription() : "")
            )).append("\r\n");
            sb.append("END:VEVENT\r\n");
        }

        sb.append("END:VCALENDAR\r\n");
        return sb.toString();
    }

    private User resolveUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String escapeIcs(String value) {
        if (value == null) return "";
        return value
                .replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n");
    }

    private CalendarFeedTokenResponse toResponse(CalendarFeedToken token) {
        return CalendarFeedTokenResponse.builder()
                .feedToken(token.getFeedToken())
                .feedPath("/api/public/calendar/" + token.getFeedToken() + ".ics")
                .includeCompleted(token.isIncludeCompleted())
                .rotatedAt(token.getRotatedAt())
                .build();
    }
}
