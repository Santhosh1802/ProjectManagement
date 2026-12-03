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
        Instant createdAt,
        String attachmentType,
        String storageProvider,
        String externalUrl,
        String externalProvider
) {
    public TaskAttachmentResponse(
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
        this(
                id,
                taskId,
                uploadedById,
                uploadedByName,
                uploadedByEmail,
                fileName,
                contentType,
                fileSize,
                createdAt,
                "FILE",
                "LOCAL",
                null,
                null
        );
    }
}
