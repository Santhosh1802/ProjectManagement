package com.Santhosh1802.ProjectManagement.integrations.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalendarFeedTokenResponse {
    private String feedToken;
    private String feedPath;
    private boolean includeCompleted;
    private Instant rotatedAt;
}
