package com.Santhosh1802.ProjectManagement.meetings.media;

import com.Santhosh1802.ProjectManagement.meetings.dto.IceServerConfigResponse;
import com.Santhosh1802.ProjectManagement.meetings.dto.IceServerConfigResponse.IceServerEntry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Component
public class ConfigurableRtcMediaProvider implements RtcMediaProvider {

    @Value("${app.rtc.provider:WEBRTC_MESH}")
    private String provider;

    @Value("${app.rtc.sfu-url:}")
    private String sfuUrl;

    @Value("${app.rtc.stun-urls:stun:stun.l.google.com:19302,stun:stun1.l.google.com:19302}")
    private String stunUrls;

    @Value("${app.rtc.turn-urls:}")
    private String turnUrls;

    @Value("${app.rtc.turn-username:}")
    private String turnUsername;

    @Value("${app.rtc.turn-credential:}")
    private String turnCredential;

    @Override
    public IceServerConfigResponse resolveConfig(UUID meetingId) {
        List<IceServerEntry> servers = new ArrayList<>();

        List<String> stunList = parseUrls(stunUrls);
        if (!stunList.isEmpty()) {
            servers.add(new IceServerEntry(stunList, null, null));
        }

        List<String> turnList = parseUrls(turnUrls);
        if (!turnList.isEmpty()) {
            servers.add(new IceServerEntry(
                    turnList,
                    turnUsername == null || turnUsername.isBlank() ? null : turnUsername.trim(),
                    turnCredential == null || turnCredential.isBlank() ? null : turnCredential.trim()
            ));
        }

        String normalizedProvider = (provider == null || provider.isBlank())
                ? "WEBRTC_MESH"
                : provider.trim().toUpperCase();

        String normalizedSfuUrl = (sfuUrl == null || sfuUrl.isBlank()) ? null : sfuUrl.trim();

        return new IceServerConfigResponse(normalizedProvider, normalizedSfuUrl, servers);
    }

    private List<String> parseUrls(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
