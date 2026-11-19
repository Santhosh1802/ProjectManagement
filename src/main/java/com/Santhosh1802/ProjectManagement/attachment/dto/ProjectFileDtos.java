package com.Santhosh1802.ProjectManagement.attachment.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ProjectFileDtos {

    private ProjectFileDtos() {
    }

    public record ProjectFileResponse(
            UUID id,
            UUID projectId,
            UUID channelId,
            UUID uploadedById,
            String uploadedByName,
            String uploadedByEmail,
            String fileName,
            String contentType,
            long fileSize,
            String sourceType,
            String downloadUrl,
            Instant createdAt
    ) {
    }

    public record ProjectStorageSummaryResponse(
            UUID projectId,
            long usedBytes,
            long maxBytes,
            int maxStorageMb,
            List<ProjectFileResponse> files
    ) {
    }
}
