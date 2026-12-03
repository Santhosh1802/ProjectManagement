package com.Santhosh1802.ProjectManagement.meetings.entity;

import com.Santhosh1802.ProjectManagement.chat.entity.ChatChannel;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.whiteboard.entity.Whiteboard;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "meetings", indexes = {
        @Index(name = "idx_meetings_workspace_status", columnList = "workspace_id, status"),
        @Index(name = "idx_meetings_project_id", columnList = "project_id"),
        @Index(name = "idx_meetings_chat_channel_id", columnList = "chat_channel_id"),
        @Index(name = "idx_meetings_scheduled_start", columnList = "workspace_id, scheduled_start_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Meeting {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspace workspace;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_channel_id")
    private ChatChannel chatChannel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "whiteboard_id")
    private Whiteboard whiteboard;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    private User host;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MeetingMode mode = MeetingMode.VIDEO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MeetingStatus status = MeetingStatus.LIVE;

    @Column(name = "join_code", nullable = false, unique = true, length = 32)
    private String joinCode;

    @Column(name = "scheduled_start_at")
    private Instant scheduledStartAt;

    @Column(name = "scheduled_end_at")
    private Instant scheduledEndAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "meeting_notes", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String meetingNotes = "";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
