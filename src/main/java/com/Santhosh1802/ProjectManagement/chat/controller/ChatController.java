package com.Santhosh1802.ProjectManagement.chat.controller;

import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.ChatChannelResponse;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.ChatMessageResponse;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.CreateChannelRequest;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.EditMessageRequest;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.ReactMessageRequest;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.SendMessageRequest;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.UpdateChannelRequest;
import com.Santhosh1802.ProjectManagement.chat.service.ChatService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/channels")
    public ResponseEntity<ApiResponse<List<ChatChannelResponse>>> listChannels(
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            @RequestParam(required = false) UUID projectId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Chat channels retrieved successfully",
                chatService.listChannels(workspaceId, projectId, authentication)
        ));
    }

    @PostMapping("/channels")
    public ResponseEntity<ApiResponse<ChatChannelResponse>> createChannel(
            @Valid @RequestBody CreateChannelRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        ChatChannelResponse created = chatService.createChannel(request, workspaceId, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Chat channel created successfully",
                created
        ));
    }

    @PutMapping("/channels/{channelId}")
    public ResponseEntity<ApiResponse<ChatChannelResponse>> updateChannel(
            @PathVariable UUID channelId,
            @Valid @RequestBody UpdateChannelRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Chat channel updated successfully",
                chatService.updateChannel(channelId, request, workspaceId, authentication)
        ));
    }

    @PostMapping("/direct/{targetUserId}")
    public ResponseEntity<ApiResponse<ChatChannelResponse>> startDirectMessage(
            @PathVariable UUID targetUserId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Direct chat ready",
                chatService.startDirectMessage(targetUserId, workspaceId, authentication)
        ));
    }

    @GetMapping("/channels/{channelId}/messages")
    public ResponseEntity<ApiResponse<List<ChatMessageResponse>>> listMessages(
            @PathVariable UUID channelId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) Instant before,
            @RequestParam(required = false) String query,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Messages retrieved successfully",
                chatService.listMessages(channelId, workspaceId, limit, before, query, authentication)
        ));
    }

    @PostMapping("/channels/{channelId}/messages")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> sendMessage(
            @PathVariable UUID channelId,
            @Valid @RequestBody SendMessageRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        ChatMessageResponse sent = chatService.sendMessage(channelId, request, workspaceId, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Message sent successfully",
                sent
        ));
    }

    @PostMapping(value = "/channels/{channelId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ChatMessageResponse>> uploadChatAttachment(
            @PathVariable UUID channelId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "caption", required = false) String caption,
            @RequestParam(value = "replyToId", required = false) UUID replyToId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        ChatMessageResponse sent = chatService.uploadChatAttachment(
                channelId, file, caption, replyToId, workspaceId, authentication
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Attachment sent successfully",
                sent
        ));
    }

    @PutMapping("/channels/{channelId}/messages/{messageId}")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> editMessage(
            @PathVariable UUID channelId,
            @PathVariable UUID messageId,
            @Valid @RequestBody EditMessageRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        ChatMessageResponse updated = chatService.editMessage(channelId, messageId, request, workspaceId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Message updated successfully",
                updated
        ));
    }

    @PostMapping("/channels/{channelId}/messages/{messageId}/reactions")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> toggleReaction(
            @PathVariable UUID channelId,
            @PathVariable UUID messageId,
            @Valid @RequestBody ReactMessageRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        ChatMessageResponse updated = chatService.toggleReaction(channelId, messageId, request, workspaceId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Message reaction updated",
                updated
        ));
    }

    @PostMapping("/channels/{channelId}/messages/{messageId}/pin")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> togglePinMessage(
            @PathVariable UUID channelId,
            @PathVariable UUID messageId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        ChatMessageResponse updated = chatService.togglePinMessage(channelId, messageId, workspaceId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Message pin status updated",
                updated
        ));
    }

    @DeleteMapping("/channels/{channelId}/messages/{messageId}")
    public ResponseEntity<ApiResponse<Void>> deleteMessage(
            @PathVariable UUID channelId,
            @PathVariable UUID messageId,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        chatService.deleteMessage(channelId, messageId, workspaceId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Message deleted successfully",
                null
        ));
    }
}
