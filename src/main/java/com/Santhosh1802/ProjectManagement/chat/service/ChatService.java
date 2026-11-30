package com.Santhosh1802.ProjectManagement.chat.service;

import com.Santhosh1802.ProjectManagement.attachment.dto.ProjectFileDtos.ProjectFileResponse;
import com.Santhosh1802.ProjectManagement.attachment.service.ProjectFileService;
import com.Santhosh1802.ProjectManagement.projects.authorization.ProjectMemberAuthorization;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.ChatChannelResponse;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.ChatMessageResponse;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.CreateChannelRequest;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.EditMessageRequest;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.ReactMessageRequest;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.SendMessageRequest;
import com.Santhosh1802.ProjectManagement.chat.dto.ChatDtos.UpdateChannelRequest;
import com.Santhosh1802.ProjectManagement.chat.entity.ChatChannel;
import com.Santhosh1802.ProjectManagement.chat.entity.ChatMessage;
import com.Santhosh1802.ProjectManagement.chat.repository.ChatChannelRepository;
import com.Santhosh1802.ProjectManagement.chat.repository.ChatMessageRepository;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.notification.dto.response.NotificationResponse;
import com.Santhosh1802.ProjectManagement.notification.entity.Notification;
import com.Santhosh1802.ProjectManagement.notification.entity.NotificationType;
import com.Santhosh1802.ProjectManagement.notification.repository.NotificationRepository;
import com.Santhosh1802.ProjectManagement.platform.realtime.service.RealtimePushService;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.service.WorkspaceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ChatService {

    private static final Pattern MENTION_PATTERN = Pattern.compile("@([a-zA-Z0-9_.-]+)");

    private final ChatChannelRepository channelRepository;
    private final ChatMessageRepository messageRepository;
    private final WorkspaceService workspaceService;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectMemberAuthorization projectMemberAuthorization;
    private final RealtimePushService realtimePushService;
    private final ProjectFileService projectFileService;
    private final NotificationRepository notificationRepository;

    public ChatService(
            ChatChannelRepository channelRepository,
            ChatMessageRepository messageRepository,
            WorkspaceService workspaceService,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ProjectMemberAuthorization projectMemberAuthorization,
            RealtimePushService realtimePushService,
            @Autowired(required = false) ProjectFileService projectFileService,
            @Autowired(required = false) NotificationRepository notificationRepository
    ) {
        this.channelRepository = channelRepository;
        this.messageRepository = messageRepository;
        this.workspaceService = workspaceService;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.projectMemberAuthorization = projectMemberAuthorization;
        this.realtimePushService = realtimePushService;
        this.projectFileService = projectFileService;
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public List<ChatChannelResponse> listChannels(UUID workspaceId, UUID projectId, Authentication authentication) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);
        List<ChatChannel> channels = projectId != null
                ? channelRepository.findByWorkspaceIdAndProjectIdOrderByLastMessageAtDesc(workspace.getId(), projectId)
                : channelRepository.findByWorkspaceIdOrderByLastMessageAtDesc(workspace.getId());

        if (projectId == null && channels.isEmpty()) {
            User actor = userRepository.findByEmail(authentication.getName())
                    .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
            ChatChannel general = ChatChannel.builder()
                    .name("General Workspace Chat")
                    .description("Default workspace-wide channel for team discussions")
                    .workspace(workspace)
                    .createdBy(actor)
                    .lastMessageAt(Instant.now())
                    .build();
            channels = List.of(channelRepository.save(general));
        }

        return channels.stream()
                .filter(c -> canAccessChannelScope(c, authentication))
                .map(c -> toChannelResponse(c, authentication.getName()))
                .toList();
    }

    /**
     * Automatically provisions a project-scoped chat channel when a new Project is created
     * and posts a welcome SYSTEM message.
     */
    @Transactional
    public void ensureProjectChannelAndAnnounceCreation(Project project, User owner) {
        if (project == null || owner == null) {
            return;
        }
        Workspace ws = project.getWorkspace();
        if (ws == null && workspaceService != null) {
            ws = workspaceService.provisionPersonalWorkspace(owner);
        }
        if (ws == null) {
            return;
        }
        final Workspace effectiveWorkspace = ws;
        ChatChannel channel = channelRepository.findFirstByProjectIdOrderByCreatedAtAsc(project.getId())
                .orElseGet(() -> channelRepository.save(ChatChannel.builder()
                        .name(project.getName())
                        .description(project.getDescription() != null && !project.getDescription().isBlank()
                                ? project.getDescription()
                                : "Project chat for " + project.getName())
                        .channelType("GROUP")
                        .workspace(effectiveWorkspace)
                        .project(project)
                        .createdBy(owner)
                        .lastMessageAt(Instant.now())
                        .build()));

        ChatMessage sysMsg = messageRepository.save(ChatMessage.builder()
                .channel(channel)
                .sender(owner)
                .messageType("SYSTEM")
                .content("🎉 Project chat group created for \"" + project.getName() + "\" by " + formatName(owner))
                .createdAt(Instant.now())
                .build());

        channel.setLastMessageAt(sysMsg.getCreatedAt());
        channelRepository.save(channel);
        realtimePushService.broadcastChatMessage(channel.getId(), toMessageResponse(sysMsg));
    }

    /**
     * Automatically posts a "user joined the chat" SYSTEM message into the project's chat channel
     * whenever a new member is added to a project.
     */
    @Transactional
    public void announceMemberJoinedProject(Project project, User joinedUser, String roleName) {
        if (project == null || joinedUser == null) {
            return;
        }
        Workspace ws = project.getWorkspace();
        if (ws == null && project.getOwner() != null && workspaceService != null) {
            ws = workspaceService.provisionPersonalWorkspace(project.getOwner());
        }
        if (ws == null) {
            return;
        }
        final Workspace effectiveWorkspace = ws;
        User creator = project.getOwner() != null ? project.getOwner() : joinedUser;

        ChatChannel channel = channelRepository.findFirstByProjectIdOrderByCreatedAtAsc(project.getId())
                .orElseGet(() -> channelRepository.save(ChatChannel.builder()
                        .name(project.getName())
                        .description("Project chat for " + project.getName())
                        .channelType("GROUP")
                        .workspace(effectiveWorkspace)
                        .project(project)
                        .createdBy(creator)
                        .lastMessageAt(Instant.now())
                        .build()));

        String formattedRole = roleName != null && !roleName.isBlank()
                ? roleName.substring(0, 1).toUpperCase() + roleName.substring(1).toLowerCase()
                : "Member";

        ChatMessage sysMsg = messageRepository.save(ChatMessage.builder()
                .channel(channel)
                .sender(joinedUser)
                .messageType("SYSTEM")
                .content("👋 " + formatName(joinedUser) + " (" + formattedRole + ") joined the project chat")
                .createdAt(Instant.now())
                .build());

        channel.setLastMessageAt(sysMsg.getCreatedAt());
        channelRepository.save(channel);
        realtimePushService.broadcastChatMessage(channel.getId(), toMessageResponse(sysMsg));
    }

    @Transactional
    public ChatChannelResponse startDirectMessage(UUID targetUserId, UUID workspaceId, Authentication authentication) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);
        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new UserNotFoundException("Target user not found"));

        if (currentUser.getId().equals(targetUser.getId())) {
            throw new IllegalArgumentException("Cannot start a direct chat with yourself");
        }

        ChatChannel channel = channelRepository
                .findDirectChannelBetween(workspace.getId(), currentUser.getId(), targetUser.getId())
                .orElseGet(() -> channelRepository.save(ChatChannel.builder()
                        .name(formatName(targetUser))
                        .description("Direct message")
                        .channelType("DIRECT")
                        .workspace(workspace)
                        .createdBy(currentUser)
                        .directUser(targetUser)
                        .lastMessageAt(Instant.now())
                        .build()));

        return toChannelResponse(channel, authentication.getName());
    }

    @Transactional
    public ChatChannelResponse createChannel(CreateChannelRequest request, UUID workspaceId, Authentication authentication) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);
        User creator = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        Project project = null;
        if (request.projectId() != null) {
            project = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> new ProjectNotFoundException("Project not found: " + request.projectId()));
            if (!SecurityUtil.isAdmin(authentication)
                    && !projectMemberAuthorization.canViewProject(project.getId(), authentication)) {
                throw new AccessDeniedException("You must be a member of the selected project to create a project chat");
            }
        }

        ChatChannel savedChannel = channelRepository.save(ChatChannel.builder()
                .name(request.name().trim())
                .description(request.description() != null ? request.description().trim() : "")
                .workspace(workspace)
                .project(project)
                .createdBy(creator)
                .lastMessageAt(Instant.now())
                .build());

        messageRepository.save(ChatMessage.builder()
                .channel(savedChannel)
                .sender(creator)
                .messageType("SYSTEM")
                .content("✨ " + formatName(creator) + " created \"" + savedChannel.getName() + "\"")
                .createdAt(Instant.now())
                .build());

        return toChannelResponse(savedChannel, authentication.getName());
    }

    @Transactional
    public ChatChannelResponse updateChannel(UUID channelId, UpdateChannelRequest request, UUID workspaceId, Authentication authentication) {
        ChatChannel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("Chat channel not found: " + channelId));
        validateChannelAccess(channel, workspaceId, authentication);

        channel.setName(request.name().trim());
        if (request.description() != null) {
            channel.setDescription(request.description().trim());
        }
        if (Boolean.TRUE.equals(request.workspaceWide())) {
            channel.setProject(null);
        } else if (request.projectId() != null) {
            Project project = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> new ProjectNotFoundException("Project not found: " + request.projectId()));
            if (!SecurityUtil.isAdmin(authentication)
                    && !projectMemberAuthorization.canViewProject(project.getId(), authentication)) {
                throw new AccessDeniedException("You must be a member of the selected project to assign this chat group");
            }
            channel.setProject(project);
        }

        return toChannelResponse(channelRepository.save(channel), authentication.getName());
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> listMessages(
            UUID channelId,
            UUID workspaceId,
            Authentication authentication
    ) {
        return listMessages(channelId, workspaceId, 30, null, null, authentication);
    }

    /**
     * WhatsApp-style paginated message retrieval (fetches newest N messages or messages before a cursor),
     * while supporting full-history server-side search when `query` is provided.
     */
    @Transactional(readOnly = true)
    public List<ChatMessageResponse> listMessages(
            UUID channelId,
            UUID workspaceId,
            Integer limit,
            Instant before,
            String query,
            Authentication authentication
    ) {
        ChatChannel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("Chat channel not found: " + channelId));
        validateChannelAccess(channel, workspaceId, authentication);

        // Full-history search across ALL messages in the database when query is present
        if (query != null && !query.trim().isEmpty()) {
            return messageRepository.searchInChannel(channelId, query.trim())
                    .stream()
                    .map(this::toMessageResponse)
                    .toList();
        }

        int safeLimit = limit != null && limit > 0 ? Math.min(limit, 100) : 30;
        List<ChatMessage> pageContent = before != null
                ? messageRepository.findByChannelIdAndCreatedAtBeforeOrderByCreatedAtDesc(
                        channelId, before, PageRequest.of(0, safeLimit)).getContent()
                : messageRepository.findByChannelIdOrderByCreatedAtDesc(
                        channelId, PageRequest.of(0, safeLimit)).getContent();

        List<ChatMessage> chronological = new ArrayList<>(pageContent);
        Collections.reverse(chronological);

        return chronological.stream()
                .map(this::toMessageResponse)
                .toList();
    }

    @Transactional
    public ChatMessageResponse sendMessage(UUID channelId, SendMessageRequest request, UUID workspaceId, Authentication authentication) {
        ChatChannel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("Chat channel not found: " + channelId));
        validateChannelAccess(channel, workspaceId, authentication);

        User sender = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        String replyPreview = null;
        String replySenderName = null;
        if (request.replyToId() != null) {
            Optional<ChatMessage> targetOpt = messageRepository.findById(request.replyToId());
            if (targetOpt.isPresent()) {
                ChatMessage target = targetOpt.get();
                String text = target.getContent();
                replyPreview = text.length() > 140 ? text.substring(0, 140) + "..." : text;
                replySenderName = formatName(target.getSender());
            }
        }

        ChatMessage saved = messageRepository.save(ChatMessage.builder()
                .channel(channel)
                .sender(sender)
                .messageType("USER")
                .content(request.content().trim())
                .replyToId(request.replyToId())
                .replyPreview(replyPreview)
                .replySenderName(replySenderName)
                .attachmentUrl(request.attachmentUrl())
                .attachmentName(request.attachmentName())
                .attachmentType(request.attachmentType())
                .attachmentSize(request.attachmentSize())
                .build());

        channel.setLastMessageAt(saved.getCreatedAt() != null ? saved.getCreatedAt() : Instant.now());
        channelRepository.save(channel);

        ChatMessageResponse response = toMessageResponse(saved);
        realtimePushService.broadcastChatMessage(channelId, response);
        dispatchChatNotifications(channel, saved, sender);
        return response;
    }

    @Transactional
    public ChatMessageResponse uploadChatAttachment(
            UUID channelId,
            MultipartFile file,
            String caption,
            UUID replyToId,
            UUID workspaceId,
            Authentication authentication
    ) {
        if (projectFileService == null) {
            throw new IllegalStateException("File storage service is not available");
        }
        ChatChannel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("Chat channel not found: " + channelId));
        validateChannelAccess(channel, workspaceId, authentication);

        User sender = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        ProjectFileResponse stored = projectFileService.storeChatAttachment(
                channel.getProject(),
                channelId,
                file,
                sender
        );

        String effectiveCaption = caption != null && !caption.trim().isEmpty()
                ? caption.trim()
                : "📎 Shared file: " + stored.fileName();

        return sendMessage(
                channelId,
                new SendMessageRequest(
                        effectiveCaption,
                        replyToId,
                        stored.downloadUrl(),
                        stored.fileName(),
                        stored.contentType(),
                        stored.fileSize()
                ),
                workspaceId,
                authentication
        );
    }

    @Transactional
    public ChatMessageResponse editMessage(
            UUID channelId,
            UUID messageId,
            EditMessageRequest request,
            UUID workspaceId,
            Authentication authentication
    ) {
        ChatChannel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("Chat channel not found: " + channelId));
        validateChannelAccess(channel, workspaceId, authentication);

        ChatMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("Message not found: " + messageId));

        if (!message.getChannel().getId().equals(channelId)) {
            throw new IllegalArgumentException("Message does not belong to channel");
        }

        boolean isSender = message.getSender().getEmail().equalsIgnoreCase(authentication.getName());
        if (!isSender) {
            throw new AccessDeniedException("Only the sender can edit this message");
        }

        message.setContent(request.content().trim());
        message.setEdited(true);
        ChatMessage saved = messageRepository.save(message);

        ChatMessageResponse response = toMessageResponse(saved);
        realtimePushService.broadcastChatMessage(channelId, response);
        return response;
    }

    @Transactional
    public ChatMessageResponse toggleReaction(
            UUID channelId,
            UUID messageId,
            ReactMessageRequest request,
            UUID workspaceId,
            Authentication authentication
    ) {
        ChatChannel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("Chat channel not found: " + channelId));
        validateChannelAccess(channel, workspaceId, authentication);

        ChatMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("Message not found: " + messageId));

        String emoji = request.emoji().trim();
        String userEmail = authentication.getName().toLowerCase();

        Map<String, List<String>> reactions = parseReactionsString(message.getReactionsJson());
        List<String> users = new ArrayList<>(reactions.getOrDefault(emoji, List.of()));
        if (users.contains(userEmail)) {
            users.remove(userEmail);
        } else {
            users.add(userEmail);
        }
        if (users.isEmpty()) {
            reactions.remove(emoji);
        } else {
            reactions.put(emoji, users);
        }

        message.setReactionsJson(serializeReactionsMap(reactions));
        ChatMessage saved = messageRepository.save(message);

        ChatMessageResponse response = toMessageResponse(saved);
        realtimePushService.broadcastChatMessage(channelId, response);
        return response;
    }

    @Transactional
    public ChatMessageResponse togglePinMessage(
            UUID channelId,
            UUID messageId,
            UUID workspaceId,
            Authentication authentication
    ) {
        ChatChannel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("Chat channel not found: " + channelId));
        validateChannelAccess(channel, workspaceId, authentication);

        ChatMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("Message not found: " + messageId));

        boolean currentlyPinned = Boolean.TRUE.equals(message.getPinned());
        message.setPinned(!currentlyPinned);
        ChatMessage saved = messageRepository.save(message);

        ChatMessageResponse response = toMessageResponse(saved);
        realtimePushService.broadcastChatMessage(channelId, response);
        return response;
    }

    @Transactional
    public void deleteMessage(UUID channelId, UUID messageId, UUID workspaceId, Authentication authentication) {
        ChatChannel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("Chat channel not found: " + channelId));
        validateChannelAccess(channel, workspaceId, authentication);

        ChatMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("Message not found: " + messageId));

        boolean isAdmin = SecurityUtil.isAdmin(authentication);
        boolean isSender = message.getSender().getEmail().equalsIgnoreCase(authentication.getName());
        if (!isAdmin && !isSender) {
            throw new AccessDeniedException("Only the sender or an admin can delete this message");
        }
        messageRepository.delete(message);
    }

    private void dispatchChatNotifications(ChatChannel channel, ChatMessage message, User sender) {
        if (notificationRepository == null) {
            return;
        }
        try {
            Set<User> notifiedUsers = new HashSet<>();
            UUID projectId = channel.getProject() != null ? channel.getProject().getId() : null;
            String preview = message.getContent().length() > 90
                    ? message.getContent().substring(0, 90) + "..."
                    : message.getContent();

            // 1. Direct Message recipient notification
            if ("DIRECT".equalsIgnoreCase(channel.getChannelType())) {
                User other = channel.getCreatedBy() != null && channel.getCreatedBy().getId().equals(sender.getId())
                        ? channel.getDirectUser()
                        : channel.getCreatedBy();
                if (other != null && !other.getId().equals(sender.getId())) {
                    saveAndPushNotification(
                            other,
                            NotificationType.CHAT_MESSAGE,
                            "Direct Message from " + formatName(sender),
                            preview,
                            projectId,
                            sender.getId()
                    );
                    notifiedUsers.add(other);
                }
            }

            // 2. @Mention notifications
            Matcher matcher = MENTION_PATTERN.matcher(message.getContent());
            Set<String> handles = new HashSet<>();
            while (matcher.find()) {
                handles.add(matcher.group(1).toLowerCase());
            }
            if (!handles.isEmpty()) {
                List<User> allUsers = userRepository.findAll();
                for (User candidate : allUsers) {
                    if (candidate.getId().equals(sender.getId()) || notifiedUsers.contains(candidate)) {
                        continue;
                    }
                    String compactName = formatName(candidate).replaceAll("\\s+", "").toLowerCase();
                    String firstLower = candidate.getFirstName() != null ? candidate.getFirstName().toLowerCase() : "";
                    if (handles.contains("everyone")
                            || handles.contains("here")
                            || handles.contains(compactName)
                            || (!firstLower.isEmpty() && handles.contains(firstLower))) {
                        saveAndPushNotification(
                                candidate,
                                NotificationType.CHAT_MENTION,
                                formatName(sender) + " mentioned you in #" + channel.getName(),
                                preview,
                                projectId,
                                sender.getId()
                        );
                        notifiedUsers.add(candidate);
                    }
                }
            }
        } catch (Exception ignored) {
            // Non-blocking notification dispatch
        }
    }

    private void saveAndPushNotification(
            User recipient,
            NotificationType type,
            String title,
            String body,
            UUID projectId,
            UUID actorId
    ) {
        Notification saved = notificationRepository.save(Notification.builder()
                .recipient(recipient)
                .type(type)
                .title(title)
                .message(body)
                .projectId(projectId)
                .actorId(actorId)
                .isRead(false)
                .build());
        realtimePushService.sendNotificationToUser(
                recipient.getEmail(),
                new NotificationResponse(
                        saved.getId(),
                        recipient.getId(),
                        saved.getType(),
                        saved.getTitle(),
                        saved.getMessage(),
                        saved.getTaskId(),
                        saved.getProjectId(),
                        saved.getActorId(),
                        saved.isRead(),
                        saved.getCreatedAt()
                )
        );
    }

    private void validateChannelAccess(ChatChannel channel, UUID workspaceId, Authentication authentication) {
        if (SecurityUtil.isAdmin(authentication)) {
            return;
        }
        UUID effectiveWorkspaceId = workspaceId != null ? workspaceId : channel.getWorkspace().getId();
        Workspace resolved = workspaceService.resolveActiveWorkspace(effectiveWorkspaceId, authentication);
        if (!channel.getWorkspace().getId().equals(resolved.getId())) {
            throw new AccessDeniedException("You do not have access to this chat channel");
        }
        if (!canAccessChannelScope(channel, authentication)) {
            throw new AccessDeniedException("You do not have access to this chat channel");
        }
    }

    private boolean canAccessChannelScope(ChatChannel channel, Authentication authentication) {
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        String email = authentication.getName();
        if ("DIRECT".equalsIgnoreCase(channel.getChannelType())) {
            boolean isCreator = channel.getCreatedBy() != null
                    && channel.getCreatedBy().getEmail().equalsIgnoreCase(email);
            boolean isDirectUser = channel.getDirectUser() != null
                    && channel.getDirectUser().getEmail().equalsIgnoreCase(email);
            return isCreator || isDirectUser;
        }
        if (channel.getProject() == null) {
            return true;
        }
        if (channel.getCreatedBy() != null
                && channel.getCreatedBy().getEmail().equalsIgnoreCase(email)) {
            return true;
        }
        return projectMemberAuthorization.canViewProject(channel.getProject().getId(), authentication);
    }

    private ChatChannelResponse toChannelResponse(ChatChannel c, String viewerEmail) {
        String lastPreview = messageRepository.findTopByChannelIdOrderByCreatedAtDesc(c.getId())
                .map(ChatMessage::getContent)
                .map(s -> s.length() > 70 ? s.substring(0, 70) + "..." : s)
                .orElse(c.getDescription());
        long count = messageRepository.countByChannelId(c.getId());

        String displayName = c.getName();
        String otherEmail = null;
        String otherAvatarUrl = null;
        if ("DIRECT".equalsIgnoreCase(c.getChannelType())) {
            boolean viewerIsCreator = c.getCreatedBy() != null
                    && c.getCreatedBy().getEmail().equalsIgnoreCase(viewerEmail);
            User other = viewerIsCreator ? c.getDirectUser() : c.getCreatedBy();
            if (other != null) {
                displayName = formatName(other);
                otherEmail = other.getEmail();
                otherAvatarUrl = other.getAvatarUrl();
            }
        }

        return new ChatChannelResponse(
                c.getId(),
                displayName,
                c.getDescription(),
                c.getChannelType() != null ? c.getChannelType() : "GROUP",
                c.getWorkspace().getId(),
                c.getProject() != null ? c.getProject().getId() : null,
                c.getProject() != null ? c.getProject().getName() : null,
                otherEmail,
                otherAvatarUrl,
                formatName(c.getCreatedBy()),
                c.getLastMessageAt() != null ? c.getLastMessageAt() : Instant.now(),
                lastPreview,
                count,
                c.getCreatedAt() != null ? c.getCreatedAt() : Instant.now()
        );
    }

    private ChatMessageResponse toMessageResponse(ChatMessage m) {
        return new ChatMessageResponse(
                m.getId(),
                m.getChannel().getId(),
                m.getSender().getId(),
                formatName(m.getSender()),
                m.getSender().getEmail(),
                m.getSender().getAvatarUrl(),
                m.getContent(),
                m.getMessageType() != null ? m.getMessageType() : "USER",
                m.getReplyToId(),
                m.getReplyPreview(),
                m.getReplySenderName(),
                m.getAttachmentUrl(),
                m.getAttachmentName(),
                m.getAttachmentType(),
                m.getAttachmentSize(),
                m.isEdited(),
                Boolean.TRUE.equals(m.getPinned()),
                parseReactionsString(m.getReactionsJson()),
                m.getCreatedAt() != null ? m.getCreatedAt() : Instant.now()
        );
    }

    private Map<String, List<String>> parseReactionsString(String raw) {
        Map<String, List<String>> map = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return map;
        }
        String[] entries = raw.split(";");
        for (String entry : entries) {
            int eq = entry.indexOf('=');
            if (eq <= 0) continue;
            String emoji = entry.substring(0, eq).trim();
            String usersPart = entry.substring(eq + 1).trim();
            if (emoji.isEmpty() || usersPart.isEmpty()) continue;
            List<String> users = Arrays.stream(usersPart.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
            if (!users.isEmpty()) {
                map.put(emoji, users);
            }
        }
        return map;
    }

    private String serializeReactionsMap(Map<String, List<String>> map) {
        if (map == null || map.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, List<String>> entry : map.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(";");
            sb.append(entry.getKey()).append("=").append(String.join(",", entry.getValue()));
        }
        return sb.toString();
    }

    private String formatName(User u) {
        if (u == null) return "Unknown";
        String full = (u.getFirstName() + (u.getLastName() != null ? " " + u.getLastName() : "")).trim();
        return full.isEmpty() ? u.getEmail() : full;
    }
}
