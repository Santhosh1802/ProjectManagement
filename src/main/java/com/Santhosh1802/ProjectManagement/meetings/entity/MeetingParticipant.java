package com.Santhosh1802.ProjectManagement.meetings.entity;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "meeting_participants",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_meeting_participants_meeting_user", columnNames = {"meeting_id", "user_id"})
        },
        indexes = {
                @Index(name = "idx_meeting_participants_meeting_status", columnList = "meeting_id, status"),
                @Index(name = "idx_meeting_participants_user_id", columnList = "user_id")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeetingParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meeting_id", nullable = false)
    private Meeting meeting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MeetingParticipantRole role = MeetingParticipantRole.PARTICIPANT;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MeetingParticipantStatus status = MeetingParticipantStatus.JOINED;

    @Column(name = "audio_muted", nullable = false)
    @Builder.Default
    private boolean audioMuted = false;

    @Column(name = "video_enabled", nullable = false)
    @Builder.Default
    private boolean videoEnabled = false;

    @Column(name = "screen_sharing", nullable = false)
    @Builder.Default
    private boolean screenSharing = false;

    @Column(name = "hand_raised", nullable = false)
    @Builder.Default
    private boolean handRaised = false;

    @Column(name = "joined_at", nullable = false)
    @Builder.Default
    private Instant joinedAt = Instant.now();

    @Column(name = "left_at")
    private Instant leftAt;
}
