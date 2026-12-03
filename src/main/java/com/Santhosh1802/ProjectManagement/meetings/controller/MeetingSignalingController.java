package com.Santhosh1802.ProjectManagement.meetings.controller;

import com.Santhosh1802.ProjectManagement.meetings.dto.MeetingSignalMessage;
import com.Santhosh1802.ProjectManagement.platform.realtime.service.RealtimePushService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.UUID;

/**
 * STOMP WebSocket signaling controller for WebRTC peer negotiation
 * (SDP offers/answers, ICE candidates, and ephemeral call reactions).
 */
@Controller
public class MeetingSignalingController {

    private final RealtimePushService realtimePushService;

    public MeetingSignalingController(RealtimePushService realtimePushService) {
        this.realtimePushService = realtimePushService;
    }

    @MessageMapping("/meetings/{meetingId}/signal")
    public void relaySignal(
            @DestinationVariable UUID meetingId,
            MeetingSignalMessage incoming
    ) {
        if (meetingId == null || incoming == null || incoming.type() == null) {
            return;
        }
        MeetingSignalMessage enriched = new MeetingSignalMessage(
                incoming.type(),
                meetingId,
                incoming.senderUserId(),
                incoming.senderName(),
                incoming.targetUserId(),
                incoming.sdp(),
                incoming.candidate(),
                incoming.payload(),
                Instant.now()
        );
        realtimePushService.broadcastMeetingEvent(meetingId, enriched);
    }
}
