package com.Santhosh1802.ProjectManagement.chat.entity;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chat_messages", indexes = {
        @Index(name = "idx_chat_messages_channel_id_created", columnList = "channel_id, created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false)
    private ChatChannel channel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "message_type", length = 20, columnDefinition = "varchar(20) default 'USER'")
    @Builder.Default
    private String messageType = "USER";

    @Column(name = "reply_to_id")
    private UUID replyToId;

    @Column(name = "reply_preview", length = 240)
    private String replyPreview;

    @Column(name = "reply_sender_name", length = 160)
    private String replySenderName;

    @Column(name = "attachment_url", length = 500)
    private String attachmentUrl;

    @Column(name = "attachment_name", length = 255)
    private String attachmentName;

    @Column(name = "attachment_type", length = 120)
    private String attachmentType;

    @Column(name = "attachment_size")
    private Long attachmentSize;

    @Column(nullable = false)
    @Builder.Default
    private boolean edited = false;

    @Column(name = "pinned", columnDefinition = "boolean default false")
    @Builder.Default
    private Boolean pinned = false;

    @Column(name = "reactions_json", columnDefinition = "TEXT")
    @Builder.Default
    private String reactionsJson = "";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
