package com.Santhosh1802.ProjectManagement.platform.realtime.service;

import com.Santhosh1802.ProjectManagement.platform.kafka.DomainEventEnvelope;
import com.Santhosh1802.ProjectManagement.notification.dto.response.NotificationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class RealtimePushService {

    private static final Logger log = LoggerFactory.getLogger(RealtimePushService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimePushService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Sends a private real-time notification payload directly to the authenticated user's queue.
     * The client subscribes to /user/queue/notifications.
     *
     * @param recipientUsername The username/email of the recipient
     * @param notification The notification DTO payload
     */
    public void sendNotificationToUser(String recipientUsername, NotificationResponse notification) {
        if (recipientUsername == null || recipientUsername.isBlank()) {
            log.warn("Cannot send realtime notification: recipientUsername is empty");
            return;
        }
        try {
            log.debug("Pushing realtime notification to user {}: {}", recipientUsername, notification.id());
            messagingTemplate.convertAndSendToUser(
                    recipientUsername,
                    "/queue/notifications",
                    notification
            );
        } catch (Exception e) {
            log.error("Failed to push realtime notification to user {}: {}", recipientUsername, e.getMessage());
        }
    }

    /**
     * Broadcasts a domain event envelope to connected STOMP clients on /topic/domain-events
     * so TanStack Query caches can invalidate selectively without page reloads.
     */
    public void broadcastDomainEvent(DomainEventEnvelope envelope) {
        if (envelope == null) {
            return;
        }
        try {
            messagingTemplate.convertAndSend("/topic/domain-events", envelope);
        } catch (Exception e) {
            log.error("Failed to broadcast domain event {}: {}", envelope.eventType(), e.getMessage());
        }
    }

    public void broadcastWhiteboardUpdate(java.util.UUID whiteboardId, Object payload) {
        if (whiteboardId == null || payload == null) {
            return;
        }
        try {
            messagingTemplate.convertAndSend("/topic/whiteboards/" + whiteboardId, payload);
        } catch (Exception e) {
            log.error("Failed to broadcast whiteboard update {}: {}", whiteboardId, e.getMessage());
        }
    }

    public void broadcastChatMessage(java.util.UUID channelId, Object payload) {
        if (channelId == null || payload == null) {
            return;
        }
        try {
            messagingTemplate.convertAndSend("/topic/chat/" + channelId, payload);
        } catch (Exception e) {
            log.error("Failed to broadcast chat message {}: {}", channelId, e.getMessage());
        }
    }

    public void broadcastMeetingEvent(java.util.UUID meetingId, Object payload) {
        if (meetingId == null || payload == null) {
            return;
        }
        try {
            messagingTemplate.convertAndSend("/topic/meetings/" + meetingId, payload);
        } catch (Exception e) {
            log.error("Failed to broadcast meeting event {}: {}", meetingId, e.getMessage());
        }
    }
}
