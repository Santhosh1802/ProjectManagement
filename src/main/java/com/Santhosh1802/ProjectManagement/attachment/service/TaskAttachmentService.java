package com.Santhosh1802.ProjectManagement.attachment.service;

import com.Santhosh1802.ProjectManagement.attachment.dto.TaskAttachmentResponse;
import com.Santhosh1802.ProjectManagement.attachment.entity.TaskAttachment;
import com.Santhosh1802.ProjectManagement.attachment.event.TaskAttachmentAddedEvent;
import com.Santhosh1802.ProjectManagement.attachment.repository.TaskAttachmentRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
public class TaskAttachmentService {

    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB

    private final TaskAttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Path uploadRoot;

    public TaskAttachmentService(
            TaskAttachmentRepository attachmentRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.storage.upload-dir:target/uploads}") String uploadDir
    ) {
        this.attachmentRepository = attachmentRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    @Transactional(readOnly = true)
    public List<TaskAttachmentResponse> listAttachments(UUID taskId, Authentication authentication) {
        if (!taskRepository.existsById(taskId)) {
            throw new TaskNotFoundException("Task not found with id: " + taskId);
        }
        return attachmentRepository.findByTaskIdOrderByCreatedAtDesc(taskId).stream()
                .map(this::toResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    @Transactional
    public TaskAttachmentResponse uploadAttachment(UUID taskId, MultipartFile file, Authentication authentication) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file cannot be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File size exceeds maximum allowed limit of 10MB");
        }

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));
        User uploader = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment";
        String sanitizedFileName = Paths.get(originalName).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        String storageKey = taskId + "/" + UUID.randomUUID() + "_" + sanitizedFileName;

        Path targetPath = uploadRoot.resolve(storageKey).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid file path");
        }

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store uploaded file", e);
        }

        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        TaskAttachment attachment = TaskAttachment.builder()
                .task(task)
                .uploadedBy(uploader)
                .fileName(sanitizedFileName)
                .contentType(contentType)
                .fileSize(file.getSize())
                .storageKey(storageKey)
                .build();

        TaskAttachment saved = attachmentRepository.save(attachment);

        UUID projectId = task.getProject() != null ? task.getProject().getId() : null;
        eventPublisher.publishEvent(TaskAttachmentAddedEvent.of(
                saved.getId(),
                task.getId(),
                projectId,
                uploader.getId(),
                saved.getFileName()
        ));

        return toResponse(saved);
    }

    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(@taskAttachmentService.resolveTaskId(#attachmentId), authentication)")
    @Transactional(readOnly = true)
    public AttachmentDownload loadAttachment(UUID attachmentId, Authentication authentication) {
        TaskAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new IllegalArgumentException("Attachment not found with id: " + attachmentId));

        Path filePath = uploadRoot.resolve(attachment.getStorageKey()).normalize();
        if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath)) {
            throw new IllegalArgumentException("Attachment file not found on storage");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            return new AttachmentDownload(attachment.getFileName(), attachment.getContentType(), resource);
        } catch (MalformedURLException e) {
            throw new RuntimeException("Failed to read attachment resource", e);
        }
    }

    @Transactional
    public void deleteAttachment(UUID attachmentId, Authentication authentication) {
        TaskAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new IllegalArgumentException("Attachment not found with id: " + attachmentId));

        boolean isAdmin = SecurityUtil.isAdmin(authentication);
        boolean isUploader = attachment.getUploadedBy() != null
                && attachment.getUploadedBy().getEmail().equalsIgnoreCase(authentication.getName());
        boolean isProjectOwner = attachment.getTask() != null
                && attachment.getTask().getProject() != null
                && attachment.getTask().getProject().getOwner() != null
                && attachment.getTask().getProject().getOwner().getEmail().equalsIgnoreCase(authentication.getName());

        if (!isAdmin && !isUploader && !isProjectOwner) {
            throw new AccessDeniedException("You are not authorized to delete this attachment");
        }

        Path filePath = uploadRoot.resolve(attachment.getStorageKey()).normalize();
        try {
            if (filePath.startsWith(uploadRoot)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
        }

        attachmentRepository.delete(attachment);
    }

    public UUID resolveTaskId(UUID attachmentId) {
        return attachmentRepository.findById(attachmentId)
                .map(a -> a.getTask().getId())
                .orElseThrow(() -> new IllegalArgumentException("Attachment not found with id: " + attachmentId));
    }

    private TaskAttachmentResponse toResponse(TaskAttachment a) {
        User u = a.getUploadedBy();
        String uploaderName = u != null
                ? (u.getFirstName() + (u.getLastName() != null ? " " + u.getLastName() : "")).trim()
                : "Unknown";
        return new TaskAttachmentResponse(
                a.getId(),
                a.getTask().getId(),
                u != null ? u.getId() : null,
                uploaderName,
                u != null ? u.getEmail() : "",
                a.getFileName(),
                a.getContentType(),
                a.getFileSize(),
                a.getCreatedAt()
        );
    }

    public record AttachmentDownload(String fileName, String contentType, Resource resource) {
    }
}
