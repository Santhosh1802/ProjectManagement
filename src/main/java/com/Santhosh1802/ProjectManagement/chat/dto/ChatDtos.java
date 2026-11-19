package com.Santhosh1802.ProjectManagement.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record CreateChannelRequest(
            @NotBlank(message = "Channel name is required")
            @Size(max = 140, message = "Channel name must be at most 140 characters")
            String name,
            @Size(max = 300, message = "Description must be at most 300 characters")
            String description,
            UUID projectId
    ) {
    }

    public record UpdateChannelRequest(
            @NotBlank(message = "Channel name is required")
            @Size(max = 140, message = "Channel name must be at most 140 characters")
            String name,
            @Size(max = 300, message = "Description must be at most 300 characters")
            String description,
            UUID projectId,
            Boolean workspaceWide
    ) {
    }

    public record SendMessageRequest(
            @NotBlank(message = "Message content is required")
            @Size(max = 4000, message = "Message is too long")
            String content,
            UUID replyToId,
            String attachmentUrl,
            String attachmentName,
            String attachmentType,
            Long attachmentSize
    ) {
        public SendMessageRequest(String content, UUID replyToId) {
            this(content, replyToId, null, null, null, null);
        }
    }

    public record EditMessageRequest(
            @NotBlank(message = "Message content is required")
            @Size(max = 4000, message = "Message is too long")
            String content
    ) {
    }

    public record ReactMessageRequest(
            @NotBlank(message = "Emoji reaction is required")
            @Size(max = 32, message = "Emoji is too long")
            String emoji
    ) {
    }

    public record ChatChannelResponse(
            UUID id,
            String name,
            String description,
            String channelType,
            UUID workspaceId,
            UUID projectId,
            String projectName,
            String directUserEmail,
            String directUserAvatarUrl,
            String createdByName,
            Instant lastMessageAt,
            String lastMessagePreview,
            long messageCount,
            Instant createdAt
    ) {
    }

    public record ChatMessageResponse(
            UUID id,
            UUID channelId,
            UUID senderId,
            String senderName,
            String senderEmail,
            String senderAvatarUrl,
            String content,
            String messageType,
            UUID replyToId,
            String replyPreview,
            String replySenderName,
            String attachmentUrl,
            String attachmentName,
            String attachmentType,
            Long attachmentSize,
            boolean edited,
            boolean pinned,
            Map<String, List<String>> reactions,
            Instant createdAt
    ) {
    }
}
