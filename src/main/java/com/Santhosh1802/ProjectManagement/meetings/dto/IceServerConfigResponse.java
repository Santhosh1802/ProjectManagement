package com.Santhosh1802.ProjectManagement.meetings.dto;

import java.util.List;

public record IceServerConfigResponse(
        String provider,
        String sfuUrl,
        List<IceServerEntry> iceServers
) {
    public record IceServerEntry(
            List<String> urls,
            String username,
            String credential
    ) {}
}
