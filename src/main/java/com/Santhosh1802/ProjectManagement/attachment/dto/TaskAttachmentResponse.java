package com.Santhosh1802.ProjectManagement.attachment.dto;

import java.time.Instant;
import java.util.UUID;

public record TaskAttachmentResponse(
        UUID id,
        UUID taskId,
        UUID uploadedById,
        String uploadedByName,
        String uploadedByEmail,
        String fileName,
        String contentType,
        long fileSize,
        Instant createdAt
) {
}
