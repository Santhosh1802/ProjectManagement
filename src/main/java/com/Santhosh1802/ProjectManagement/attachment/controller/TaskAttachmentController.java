package com.Santhosh1802.ProjectManagement.attachment.controller;

import com.Santhosh1802.ProjectManagement.attachment.dto.CreateExternalLinkAttachmentRequest;
import com.Santhosh1802.ProjectManagement.attachment.dto.TaskAttachmentResponse;
import com.Santhosh1802.ProjectManagement.attachment.service.TaskAttachmentService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class TaskAttachmentController {

    private final TaskAttachmentService attachmentService;

    public TaskAttachmentController(TaskAttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @GetMapping("/tasks/{taskId}/attachments")
    public ResponseEntity<ApiResponse<List<TaskAttachmentResponse>>> listAttachments(
            @PathVariable UUID taskId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Attachments retrieved successfully",
                attachmentService.listAttachments(taskId, authentication)
        ));
    }

    @PostMapping(value = "/tasks/{taskId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<TaskAttachmentResponse>> uploadAttachment(
            @PathVariable UUID taskId,
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        TaskAttachmentResponse uploaded = attachmentService.uploadAttachment(taskId, file, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Attachment uploaded successfully",
                uploaded
        ));
    }

    @PostMapping("/tasks/{taskId}/attachments/link")
    public ResponseEntity<ApiResponse<TaskAttachmentResponse>> attachExternalLink(
            @PathVariable UUID taskId,
            @Valid @RequestBody CreateExternalLinkAttachmentRequest request,
            Authentication authentication
    ) {
        TaskAttachmentResponse created = attachmentService.attachExternalLink(taskId, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "External link attached successfully",
                created
        ));
    }

    @GetMapping("/attachments/{attachmentId}/download")
    public ResponseEntity<Resource> downloadAttachment(
            @PathVariable UUID attachmentId,
            Authentication authentication
    ) {
        TaskAttachmentService.AttachmentDownload download = attachmentService.loadAttachment(attachmentId, authentication);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + download.fileName() + "\"")
                .body(download.resource());
    }

    @DeleteMapping("/attachments/{attachmentId}")
    public ResponseEntity<ApiResponse<Void>> deleteAttachment(
            @PathVariable UUID attachmentId,
            Authentication authentication
    ) {
        attachmentService.deleteAttachment(attachmentId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Attachment deleted successfully",
                null
        ));
    }
}
